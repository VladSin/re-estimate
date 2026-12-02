package by.restimate.expenses.application;

import by.restimate.common.api.ConflictException;
import by.restimate.common.api.NotFoundException;
import by.restimate.common.api.PageResponse;
import by.restimate.common.api.UnprocessableEntityException;
import by.restimate.expenses.api.dto.AllocationRequest;
import by.restimate.expenses.api.dto.AllocationResponse;
import by.restimate.expenses.api.dto.CreateExpenseRequest;
import by.restimate.expenses.api.dto.ExpenseResponse;
import by.restimate.expenses.domain.Expense;
import by.restimate.expenses.domain.ExpenseAllocation;
import by.restimate.expenses.infrastructure.ExpenseAllocationRepository;
import by.restimate.expenses.infrastructure.ExpenseRepository;
import by.restimate.projects.application.ProjectService;
import by.restimate.projects.domain.Project;
import by.restimate.works.infrastructure.WorkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExpenseService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ExpenseRepository expenses;
    private final ExpenseAllocationRepository allocations;
    private final ProjectService projects;
    private final WorkRepository works;

    @Transactional
    public Expense create(UUID userId, UUID projectId, CreateExpenseRequest request) {
        Project project = projects.getOwned(projectId, userId);
        if (request.workId() != null) {
            works.findByIdAndProjectId(request.workId(), projectId)
                    .orElseThrow(() -> new NotFoundException("Work item does not belong to this project"));
        }
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new UnprocessableEntityException("Amount must be positive");
        }
        if (request.currency() != null && !request.currency().equals(project.getCurrency())) {
            throw new UnprocessableEntityException("Expense currency must match the project currency");
        }
        if (request.type() == null) {
            throw new UnprocessableEntityException("Expense type is required");
        }

        Expense expense = new Expense();
        expense.setProjectId(projectId);
        expense.setCreatedBy(userId);
        expense.setWorkId(request.workId());
        expense.setType(request.type().name());
        expense.setTitle(request.title().trim());
        expense.setAmount(request.amount());
        expense.setCurrency(project.getCurrency());
        expense.setExpenseDate(request.expenseDate() == null ? LocalDate.now() : request.expenseDate());
        expense.setComment(request.comment());
        expense.setStatus("CONFIRMED");
        return expenses.save(expense);
    }

    @Transactional(readOnly = true)
    public PageResponse<ExpenseResponse> list(UUID userId, UUID projectId, int page, int size) {
        projects.getOwned(projectId, userId);
        var result = expenses.findAllByProjectIdOrderByExpenseDateDescCreatedAtDesc(projectId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE)));
        return PageResponse.from(result, expense -> response(expense, true));
    }

    @Transactional(readOnly = true)
    public ExpenseResponse get(UUID userId, UUID projectId, UUID expenseId) {
        projects.getOwned(projectId, userId);
        Expense expense = expenses.findByIdAndProjectId(expenseId, projectId)
                .orElseThrow(() -> new NotFoundException("Expense not found"));
        return response(expense, true);
    }

    @Transactional
    public AllocationResponse allocate(UUID userId, UUID projectId, UUID expenseId, AllocationRequest request) {
        projects.getOwned(projectId, userId);
        Expense expense = expenses.findByIdAndProjectId(expenseId, projectId)
                .orElseThrow(() -> new NotFoundException("Expense not found"));
        works.findByIdAndProjectId(request.workId(), projectId)
                .orElseThrow(() -> new NotFoundException("Work item does not belong to this project"));
        if (request.amount() == null || request.amount().signum() <= 0) {
            throw new UnprocessableEntityException("Allocation amount must be positive");
        }
        if (allocations.existsByExpenseIdAndWorkId(expenseId, request.workId())) {
            throw new ConflictException("Expense is already allocated to this work item");
        }
        BigDecimal allocated = allocations.sumAmountByExpenseId(expenseId);
        BigDecimal nextTotal = allocated.add(request.amount());
        if (nextTotal.compareTo(expense.getAmount()) > 0) {
            throw new UnprocessableEntityException("Allocations would exceed the expense amount");
        }
        ExpenseAllocation allocation = new ExpenseAllocation();
        allocation.setExpenseId(expenseId);
        allocation.setWorkId(request.workId());
        allocation.setAmount(request.amount());
        allocations.save(allocation);
        return AllocationResponse.from(allocation, nextTotal, expense.getAmount().subtract(nextTotal));
    }

    public ExpenseResponse response(Expense expense, boolean withAllocations) {
        List<ExpenseAllocation> items = withAllocations
                ? allocations.findAllByExpenseIdOrderByAmountDesc(expense.getId())
                : List.of();
        return ExpenseResponse.from(expense, items);
    }
}
