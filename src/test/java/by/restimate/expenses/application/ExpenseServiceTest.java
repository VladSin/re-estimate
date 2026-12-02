package by.restimate.expenses.application;

import by.restimate.common.api.ConflictException;
import by.restimate.common.api.NotFoundException;
import by.restimate.common.api.UnprocessableEntityException;
import by.restimate.expenses.api.dto.AllocationRequest;
import by.restimate.expenses.api.dto.AllocationResponse;
import by.restimate.expenses.api.dto.CreateExpenseRequest;
import by.restimate.expenses.domain.Expense;
import by.restimate.expenses.domain.ExpenseAllocation;
import by.restimate.expenses.domain.ExpenseType;
import by.restimate.expenses.infrastructure.ExpenseAllocationRepository;
import by.restimate.expenses.infrastructure.ExpenseRepository;
import by.restimate.projects.application.ProjectService;
import by.restimate.projects.domain.Project;
import by.restimate.works.domain.Work;
import by.restimate.works.infrastructure.WorkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenses;
    @Mock
    private ExpenseAllocationRepository allocations;
    @Mock
    private ProjectService projects;
    @Mock
    private WorkRepository works;

    @InjectMocks
    private ExpenseService service;

    private UUID userId;
    private UUID projectId;
    private Project project;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        projectId = UUID.randomUUID();
        project = new Project();
        project.setId(projectId);
        project.setOwnerUserId(userId);
        project.setCurrency("BYN");
        lenient().when(projects.getOwned(projectId, userId)).thenReturn(project);
        lenient().when(expenses.save(any(Expense.class))).thenAnswer(invocation -> {
            Expense expense = invocation.getArgument(0);
            expense.setId(UUID.randomUUID());
            return expense;
        });
    }

    @Test
    void createRejectsNullTypeWith422InsteadOfNpe() {
        CreateExpenseRequest request = new CreateExpenseRequest(null, null, "Tiles",
                new BigDecimal("10.00"), null, null, null);

        assertThatThrownBy(() -> service.create(userId, projectId, request))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessage("Expense type is required");
    }

    @Test
    void createRejectsCurrencyMismatch() {
        CreateExpenseRequest request = new CreateExpenseRequest(null, ExpenseType.MATERIAL, "Tiles",
                new BigDecimal("10.00"), "USD", null, null);

        assertThatThrownBy(() -> service.create(userId, projectId, request))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessage("Expense currency must match the project currency");
    }

    @Test
    void createRejectsForeignWork() {
        UUID workId = UUID.randomUUID();
        when(works.findByIdAndProjectId(workId, projectId)).thenReturn(Optional.empty());
        CreateExpenseRequest request = new CreateExpenseRequest(workId, ExpenseType.WORK, "Tiles",
                new BigDecimal("10.00"), null, null, null);

        assertThatThrownBy(() -> service.create(userId, projectId, request))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void createUsesProjectCurrencyAndDefaultsDate() {
        UUID workId = UUID.randomUUID();
        when(works.findByIdAndProjectId(workId, projectId)).thenReturn(Optional.of(new Work()));
        CreateExpenseRequest request = new CreateExpenseRequest(workId, ExpenseType.MATERIAL, " Tiles ",
                new BigDecimal("10.00"), null, null, "comment");

        Expense expense = service.create(userId, projectId, request);

        assertThat(expense.getType()).isEqualTo("MATERIAL");
        assertThat(expense.getTitle()).isEqualTo("Tiles");
        assertThat(expense.getCurrency()).isEqualTo("BYN");
        assertThat(expense.getExpenseDate()).isEqualTo(LocalDate.now());
        assertThat(expense.getCreatedBy()).isEqualTo(userId);
    }

    @Test
    void allocateRejectsDuplicateWork() {
        UUID expenseId = UUID.randomUUID();
        UUID workId = UUID.randomUUID();
        Expense expense = expense(expenseId, "100.00");
        when(expenses.findByIdAndProjectId(expenseId, projectId)).thenReturn(Optional.of(expense));
        when(works.findByIdAndProjectId(workId, projectId)).thenReturn(Optional.of(new Work()));
        when(allocations.existsByExpenseIdAndWorkId(expenseId, workId)).thenReturn(true);

        assertThatThrownBy(() -> service.allocate(userId, projectId, expenseId,
                new AllocationRequest(workId, new BigDecimal("10.00"))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void allocateRejectsAmountAboveExpense() {
        UUID expenseId = UUID.randomUUID();
        UUID workId = UUID.randomUUID();
        Expense expense = expense(expenseId, "100.00");
        when(expenses.findByIdAndProjectId(expenseId, projectId)).thenReturn(Optional.of(expense));
        when(works.findByIdAndProjectId(workId, projectId)).thenReturn(Optional.of(new Work()));
        when(allocations.sumAmountByExpenseId(expenseId)).thenReturn(new BigDecimal("95.00"));

        assertThatThrownBy(() -> service.allocate(userId, projectId, expenseId,
                new AllocationRequest(workId, new BigDecimal("10.00"))))
                .isInstanceOf(UnprocessableEntityException.class)
                .hasMessage("Allocations would exceed the expense amount");
    }

    @Test
    void allocateReturnsRemainingAmount() {
        UUID expenseId = UUID.randomUUID();
        UUID workId = UUID.randomUUID();
        Expense expense = expense(expenseId, "100.00");
        when(expenses.findByIdAndProjectId(expenseId, projectId)).thenReturn(Optional.of(expense));
        when(works.findByIdAndProjectId(workId, projectId)).thenReturn(Optional.of(new Work()));
        when(allocations.sumAmountByExpenseId(expenseId)).thenReturn(new BigDecimal("40.00"));
        when(allocations.save(any(ExpenseAllocation.class))).thenAnswer(invocation -> {
            ExpenseAllocation allocation = invocation.getArgument(0);
            allocation.setId(UUID.randomUUID());
            return allocation;
        });

        AllocationResponse response = service.allocate(userId, projectId, expenseId,
                new AllocationRequest(workId, new BigDecimal("10.00")));

        assertThat(response.allocatedTotal()).isEqualByComparingTo("50.00");
        assertThat(response.unallocatedAmount()).isEqualByComparingTo("50.00");
    }

    @Test
    void getReturnsAllocations() {
        UUID expenseId = UUID.randomUUID();
        Expense expense = expense(expenseId, "100.00");
        when(expenses.findByIdAndProjectId(expenseId, projectId)).thenReturn(Optional.of(expense));
        when(allocations.findAllByExpenseIdOrderByAmountDesc(expenseId)).thenReturn(List.of());

        var response = service.get(userId, projectId, expenseId);

        assertThat(response.id()).isEqualTo(expenseId);
        assertThat(response.allocations()).isEmpty();
    }

    private Expense expense(UUID id, String amount) {
        Expense expense = new Expense();
        expense.setId(id);
        expense.setProjectId(projectId);
        expense.setType("MATERIAL");
        expense.setTitle("Tiles");
        expense.setAmount(new BigDecimal(amount));
        expense.setCurrency("BYN");
        expense.setExpenseDate(LocalDate.now());
        return expense;
    }
}
