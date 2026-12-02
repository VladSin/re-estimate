package by.restimate.receipts.application;

import by.restimate.common.api.BadRequestException;
import by.restimate.common.api.ConflictException;
import by.restimate.common.api.PayloadTooLargeException;
import by.restimate.common.api.UnprocessableEntityException;
import by.restimate.expenses.api.dto.ExpenseResponse;
import by.restimate.expenses.domain.Expense;
import by.restimate.expenses.infrastructure.ExpenseRepository;
import by.restimate.files.application.FileStorage;
import by.restimate.projects.application.ProjectService;
import by.restimate.projects.domain.Project;
import by.restimate.receipts.api.dto.ConfirmReceiptRequest;
import by.restimate.receipts.api.dto.ReceiptResponse;
import by.restimate.receipts.domain.Receipt;
import by.restimate.receipts.infrastructure.ReceiptItemRepository;
import by.restimate.receipts.infrastructure.ReceiptRepository;
import by.restimate.works.infrastructure.WorkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReceiptServiceTest {

    private static final byte[] PNG = new byte[]{
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};

    @Mock
    private FileStorage storage;
    @Mock
    private ReceiptRepository receipts;
    @Mock
    private ReceiptItemRepository receiptItems;
    @Mock
    private ProjectService projects;
    @Mock
    private ExpenseRepository expenses;
    @Mock
    private WorkRepository works;

    @InjectMocks
    private ReceiptService service;

    private UUID userId;
    private UUID projectId;
    private Project project;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "maxBytes", 100L);
        userId = UUID.randomUUID();
        projectId = UUID.randomUUID();
        project = new Project();
        project.setId(projectId);
        project.setCurrency("BYN");
        lenient().when(projects.getOwned(projectId, userId)).thenReturn(project);
        lenient().when(receipts.save(any(Receipt.class))).thenAnswer(invocation -> {
            Receipt receipt = invocation.getArgument(0);
            receipt.setId(UUID.randomUUID());
            return receipt;
        });
        lenient().when(expenses.save(any(Expense.class))).thenAnswer(invocation -> {
            Expense expense = invocation.getArgument(0);
            expense.setId(UUID.randomUUID());
            return expense;
        });
    }

    @Test
    void uploadRejectsSignatureThatDoesNotMatchDeclaredType() {
        MockMultipartFile file = new MockMultipartFile("file", "receipt.png", "image/jpeg", PNG);

        assertThatThrownBy(() -> service.upload(userId, projectId, file))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("File content does not match the declared content type");
    }

    @Test
    void uploadRejectsUnsupportedSignature() {
        MockMultipartFile file = new MockMultipartFile("file", "receipt.txt", "text/plain",
                "hello".getBytes());

        assertThatThrownBy(() -> service.upload(userId, projectId, file))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Unsupported receipt file type");
    }

    @Test
    void uploadRejectsOversizedFile() {
        byte[] tooLarge = new byte[101];
        MockMultipartFile file = new MockMultipartFile("file", "receipt.png", "image/png", tooLarge);

        assertThatThrownBy(() -> service.upload(userId, projectId, file))
                .isInstanceOf(PayloadTooLargeException.class);
    }

    @Test
    void uploadStoresMetadataWithoutExposingStorageKey() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "../../receipt.png", "image/png", PNG);
        when(storage.store(any(), anyString(), eq("image/png"), anyLong()))
                .thenReturn(new FileStorage.StoredFile(UUID.randomUUID().toString(), "sha", PNG.length, "image/png"));

        ReceiptResponse response = service.upload(userId, projectId, file);

        assertThat(response.originalFilename()).isEqualTo(".._.._receipt.png");
        assertThat(response.contentType()).isEqualTo("image/png");
        assertThat(response.status()).isEqualTo("UPLOADED");
        verify(storage).store(any(), anyString(), eq("image/png"), anyLong());
    }

    @Test
    void confirmRequiresTotal() {
        Receipt receipt = receipt("UPLOADED", null);
        when(receipts.findByIdAndProjectIdForUpdate(receipt.getId(), projectId)).thenReturn(Optional.of(receipt));

        assertThatThrownBy(() -> service.confirm(userId, projectId, receipt.getId(), null))
                .isInstanceOf(UnprocessableEntityException.class);
    }

    @Test
    void confirmCreatesExpenseFromCorrectedTotal() {
        Receipt receipt = receipt("UPLOADED", null);
        when(receipts.findByIdAndProjectIdForUpdate(receipt.getId(), projectId)).thenReturn(Optional.of(receipt));
        ConfirmReceiptRequest request = new ConfirmReceiptRequest(new BigDecimal("55.50"), "Market",
                LocalDate.of(2026, 12, 1), null, null, null);

        ExpenseResponse response = service.confirm(userId, projectId, receipt.getId(), request);

        assertThat(response.amount()).isEqualByComparingTo("55.50");
        assertThat(response.expenseDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(response.currency()).isEqualTo("BYN");
        assertThat(receipt.getStatus()).isEqualTo("CONFIRMED");
    }

    @Test
    void confirmIsIdempotent() {
        Receipt receipt = receipt("CONFIRMED", new BigDecimal("10.00"));
        Expense existing = new Expense();
        existing.setId(UUID.randomUUID());
        existing.setProjectId(projectId);
        existing.setReceiptId(receipt.getId());
        existing.setAmount(new BigDecimal("10.00"));
        existing.setType("OTHER");
        existing.setTitle("Receipt");
        existing.setCurrency("BYN");
        existing.setExpenseDate(LocalDate.now());
        when(receipts.findByIdAndProjectIdForUpdate(receipt.getId(), projectId)).thenReturn(Optional.of(receipt));
        when(expenses.findByReceiptId(receipt.getId())).thenReturn(Optional.of(existing));

        ExpenseResponse response = service.confirm(userId, projectId, receipt.getId(), null);

        assertThat(response.id()).isEqualTo(existing.getId());
        verify(expenses, never()).save(any());
    }

    @Test
    void deleteRejectsConfirmedReceipt() {
        Receipt receipt = receipt("CONFIRMED", new BigDecimal("10.00"));
        when(receipts.findByIdAndProjectIdForUpdate(receipt.getId(), projectId)).thenReturn(Optional.of(receipt));

        assertThatThrownBy(() -> service.delete(userId, projectId, receipt.getId()))
                .isInstanceOf(ConflictException.class);
        verify(receipts, never()).delete(any());
    }

    private Receipt receipt(String status, BigDecimal total) {
        Receipt receipt = new Receipt();
        receipt.setId(UUID.randomUUID());
        receipt.setProjectId(projectId);
        receipt.setUploadedBy(userId);
        receipt.setStorageKey(UUID.randomUUID().toString());
        receipt.setOriginalFilename("receipt.png");
        receipt.setContentType("image/png");
        receipt.setFileSize(12);
        receipt.setSha256("sha");
        receipt.setStatus(status);
        receipt.setTotalAmount(total);
        return receipt;
    }
}
