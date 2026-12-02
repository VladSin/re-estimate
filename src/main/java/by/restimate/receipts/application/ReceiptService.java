package by.restimate.receipts.application;

import by.restimate.common.api.BadRequestException;
import by.restimate.common.api.ConflictException;
import by.restimate.common.api.FileStorageException;
import by.restimate.common.api.NotFoundException;
import by.restimate.common.api.PageResponse;
import by.restimate.common.api.PayloadTooLargeException;
import by.restimate.common.api.UnprocessableEntityException;
import by.restimate.expenses.api.dto.ExpenseResponse;
import by.restimate.expenses.domain.Expense;
import by.restimate.expenses.infrastructure.ExpenseRepository;
import by.restimate.files.application.FileStorage;
import by.restimate.projects.application.ProjectService;
import by.restimate.projects.domain.Project;
import by.restimate.works.infrastructure.WorkRepository;
import by.restimate.receipts.api.dto.ConfirmReceiptRequest;
import by.restimate.receipts.api.dto.ReceiptItemResponse;
import by.restimate.receipts.api.dto.ReceiptResponse;
import by.restimate.receipts.domain.Receipt;
import by.restimate.receipts.domain.ReceiptItem;
import by.restimate.receipts.infrastructure.ReceiptItemRepository;
import by.restimate.receipts.infrastructure.ReceiptRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReceiptService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");

    private final FileStorage storage;
    private final ReceiptRepository receipts;
    private final ReceiptItemRepository receiptItems;
    private final ProjectService projects;
    private final ExpenseRepository expenses;
    private final WorkRepository works;

    @Value("${app.upload.max-bytes:10485760}")
    private long maxBytes;

    @Transactional
    public ReceiptResponse upload(UUID userId, UUID projectId, MultipartFile file) {
        projects.getOwned(projectId, userId);
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File is empty");
        }
        if (file.getSize() > maxBytes) {
            throw new PayloadTooLargeException("File exceeds the upload limit");
        }
        String contentType = resolveContentType(file);
        FileStorage.StoredFile saved;
        try (InputStream input = file.getInputStream()) {
            saved = storage.store(input, file.getOriginalFilename(), contentType, file.getSize());
        } catch (IOException ex) {
            throw new FileStorageException("Unable to store the uploaded file", ex);
        }
        deleteFileOnRollback(saved.storageKey());

        Receipt receipt = new Receipt();
        receipt.setProjectId(projectId);
        receipt.setUploadedBy(userId);
        receipt.setStorageKey(saved.storageKey());
        receipt.setOriginalFilename(safeName(file.getOriginalFilename()));
        receipt.setContentType(contentType);
        receipt.setFileSize(saved.size());
        receipt.setSha256(saved.sha256());
        receipt.setStatus("UPLOADED");
        receipts.save(receipt);
        return ReceiptResponse.from(receipt, List.of(), null);
    }

    @Transactional(readOnly = true)
    public PageResponse<ReceiptResponse> list(UUID userId, UUID projectId, int page, int size) {
        projects.getOwned(projectId, userId);
        var pageResult = receipts.findAllByProjectIdOrderByCreatedAtDesc(projectId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE)));
        List<UUID> receiptIds = pageResult.getContent().stream().map(Receipt::getId).toList();
        if (receiptIds.isEmpty()) {
            return PageResponse.from(pageResult, receipt -> ReceiptResponse.from(receipt, List.of(), null));
        }
        Map<UUID, List<ReceiptItemResponse>> items = receiptItems
                .findAllByReceiptIdInOrderByDescriptionAsc(receiptIds)
                .stream()
                .collect(Collectors.groupingBy(ReceiptItem::getReceiptId,
                        Collectors.mapping(ReceiptItemResponse::from, Collectors.toList())));
        Map<UUID, UUID> expenseByReceipt = expenses.findAllByReceiptIdIn(receiptIds).stream()
                .collect(Collectors.toMap(Expense::getReceiptId, Expense::getId));
        return PageResponse.from(pageResult,
                receipt -> ReceiptResponse.from(receipt, items.getOrDefault(receipt.getId(), List.of()),
                        expenseByReceipt.get(receipt.getId())));
    }

    @Transactional(readOnly = true)
    public ReceiptDownload download(UUID userId, UUID projectId, UUID receiptId) {
        projects.getOwned(projectId, userId);
        Receipt receipt = getOwned(projectId, receiptId);
        try {
            InputStream content = storage.read(receipt.getStorageKey());
            return new ReceiptDownload(content, receipt.getOriginalFilename(), receipt.getContentType(),
                    receipt.getFileSize());
        } catch (IOException ex) {
            throw new FileStorageException("Unable to read the receipt file", ex);
        }
    }

    @Transactional
    public void delete(UUID userId, UUID projectId, UUID receiptId) {
        projects.getOwned(projectId, userId);
        Receipt receipt = receipts.findByIdAndProjectIdForUpdate(receiptId, projectId)
                .orElseThrow(() -> new NotFoundException("Receipt not found"));
        if ("CONFIRMED".equals(receipt.getStatus()) || expenses.findByReceiptId(receiptId).isPresent()) {
            throw new ConflictException("Confirmed receipts cannot be deleted because they are linked to an expense");
        }
        String storageKey = receipt.getStorageKey();
        receipts.delete(receipt);
        deleteFileAfterCommit(storageKey);
    }

    @Transactional
    public ExpenseResponse confirm(UUID userId, UUID projectId, UUID receiptId, ConfirmReceiptRequest request) {
        Project project = projects.getOwned(projectId, userId);
        Receipt receipt = receipts.findByIdAndProjectIdForUpdate(receiptId, projectId)
                .orElseThrow(() -> new NotFoundException("Receipt not found"));

        if ("CONFIRMED".equals(receipt.getStatus())) {
            Expense existing = expenses.findByReceiptId(receiptId)
                    .orElseThrow(() -> new ConflictException("Receipt is marked as confirmed but no expense exists"));
            return ExpenseResponse.from(existing, List.of());
        }

        ConfirmReceiptRequest corrections = request == null
                ? new ConfirmReceiptRequest(null, null, null, null, null, null)
                : request;
        if (corrections.totalAmount() != null) {
            if (corrections.totalAmount().signum() <= 0) {
                throw new UnprocessableEntityException("Receipt total amount must be positive");
            }
            receipt.setTotalAmount(corrections.totalAmount());
        }
        if (corrections.merchant() != null) {
            receipt.setMerchant(truncate(corrections.merchant().trim(), 180));
        }
        if (corrections.receiptDate() != null) {
            receipt.setReceiptDate(corrections.receiptDate());
        }
        if (corrections.workId() != null) {
            works.findByIdAndProjectId(corrections.workId(), projectId)
                    .orElseThrow(() -> new NotFoundException("Work item does not belong to this project"));
        }
        if (receipt.getTotalAmount() == null || receipt.getTotalAmount().signum() <= 0) {
            throw new UnprocessableEntityException(
                    "Receipt total amount is required before confirmation; supply totalAmount in the request");
        }

        Expense expense = new Expense();
        expense.setProjectId(projectId);
        expense.setCreatedBy(userId);
        expense.setReceiptId(receiptId);
        expense.setWorkId(corrections.workId());
        expense.setType(corrections.type() == null ? "OTHER" : corrections.type().name());
        expense.setTitle(receiptTitle(receipt));
        expense.setAmount(receipt.getTotalAmount());
        expense.setCurrency(project.getCurrency());
        expense.setExpenseDate(receipt.getReceiptDate() == null ? LocalDate.now() : receipt.getReceiptDate());
        expense.setComment(corrections.comment() == null || corrections.comment().isBlank()
                ? "Confirmed from receipt " + receipt.getId()
                : truncate(corrections.comment().trim(), 1000));
        expense.setStatus("CONFIRMED");
        expenses.save(expense);

        receipt.setStatus("CONFIRMED");
        return ExpenseResponse.from(expense, List.of());
    }

    private Receipt getOwned(UUID projectId, UUID receiptId) {
        return receipts.findByIdAndProjectId(receiptId, projectId)
                .orElseThrow(() -> new NotFoundException("Receipt not found"));
    }

    private String receiptTitle(Receipt receipt) {
        if (receipt.getMerchant() != null && !receipt.getMerchant().isBlank()) {
            return truncate(receipt.getMerchant().trim(), 180);
        }
        if (receipt.getReceiptNumber() != null && !receipt.getReceiptNumber().isBlank()) {
            return truncate("Receipt " + receipt.getReceiptNumber().trim(), 180);
        }
        return "Receipt " + receipt.getId();
    }

    private String resolveContentType(MultipartFile file) {
        String declared = file.getContentType();
        if (declared != null && !declared.isBlank() && !ALLOWED_CONTENT_TYPES.contains(declared)) {
            throw new BadRequestException("Unsupported receipt file type");
        }
        String detected = detectContentType(file);
        if (detected == null) {
            throw new BadRequestException("File signature is not a supported image or PDF");
        }
        if (declared != null && !declared.isBlank() && !declared.equals(detected)) {
            throw new BadRequestException("File content does not match the declared content type");
        }
        return detected;
    }

    private String detectContentType(MultipartFile file) {
        byte[] header = new byte[12];
        int read;
        try (InputStream input = file.getInputStream()) {
            read = input.read(header);
        } catch (IOException ex) {
            throw new FileStorageException("Unable to inspect the uploaded file", ex);
        }
        if (read >= 3 && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8
                && (header[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (read >= 8 && (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N'
                && header[3] == 'G' && (header[4] & 0xFF) == 0x0D && (header[5] & 0xFF) == 0x0A
                && (header[6] & 0xFF) == 0x1A && (header[7] & 0xFF) == 0x0A) {
            return "image/png";
        }
        if (read >= 12 && header[0] == 'R' && header[1] == 'I' && header[2] == 'F' && header[3] == 'F'
                && header[8] == 'W' && header[9] == 'E' && header[10] == 'B' && header[11] == 'P') {
            return "image/webp";
        }
        if (read >= 5 && header[0] == '%' && header[1] == 'P' && header[2] == 'D' && header[3] == 'F'
                && header[4] == '-') {
            return "application/pdf";
        }
        return null;
    }

    private String safeName(String name) {
        if (name == null || name.isBlank()) {
            return "receipt";
        }
        String sanitized = name.replace('\\', '_').replace('/', '_')
                .replaceAll("\\p{Cntrl}", "_").trim();
        if (sanitized.isBlank()) {
            return "receipt";
        }
        return truncate(sanitized, 180);
    }

    private String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }

    private void deleteFileOnRollback(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    deleteQuietly(storageKey);
                }
            }
        });
    }

    private void deleteFileAfterCommit(String storageKey) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            deleteQuietly(storageKey);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteQuietly(storageKey);
            }
        });
    }

    private void deleteQuietly(String storageKey) {
        try {
            storage.delete(storageKey);
        } catch (IOException ex) {
            log.error("Unable to delete receipt file {}", storageKey, ex);
        }
    }
}
