package by.restimate.expenses.application;

import by.restimate.expenses.domain.Expense;
import by.restimate.expenses.infrastructure.ExpenseRepository;
import by.restimate.projects.application.ProjectService;
import by.restimate.works.infrastructure.WorkRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class ExpenseService {
    private final ExpenseRepository expenses;
    private final ProjectService projects;
    private final WorkRepository works;

    public record CreateExpense(UUID workId, String type, String title, BigDecimal amount, String currency,
                                LocalDate expenseDate, String comment) {
    }

    @Transactional
    public Expense create(UUID userId, UUID projectId, CreateExpense r) {
        projects.getOwned(projectId, userId);
        if (r.workId() != null)
            works.findByIdAndProjectId(r.workId(), projectId).orElseThrow(() -> new IllegalArgumentException("Work item does not belong to this project"));
        if (r.amount() == null || r.amount().signum() <= 0)
            throw new IllegalArgumentException("Amount must be positive");
        if (!Set.of("MATERIAL", "WORK", "OTHER").contains(r.type()))
            throw new IllegalArgumentException("Unsupported expense type");
        Expense e = new Expense();
        e.setProjectId(projectId);
        e.setCreatedBy(userId);
        e.setWorkId(r.workId());
        e.setType(r.type());
        e.setTitle(r.title().trim());
        e.setAmount(r.amount());
        e.setCurrency(r.currency() == null ? "BYN" : r.currency());
        e.setExpenseDate(r.expenseDate() == null ? LocalDate.now() : r.expenseDate());
        e.setComment(r.comment());
        return expenses.save(e);
    }

    @Transactional(readOnly = true)
    public List<Expense> list(UUID userId, UUID projectId) {
        projects.getOwned(projectId, userId);
        return expenses.findAllByProjectIdOrderByExpenseDateDesc(projectId);
    }
}
