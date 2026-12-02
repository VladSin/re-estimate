package by.restimate.expenses.api.dto;

import by.restimate.expenses.domain.Expense;
import by.restimate.expenses.domain.ExpenseAllocation;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(name = "ExpenseResponse", description = "Actual expense representation")
public record ExpenseResponse(
        UUID id,
        UUID projectId,
        UUID workId,
        UUID receiptId,
        String type,
        String title,
        BigDecimal amount,
        String currency,
        LocalDate expenseDate,
        String comment,
        String status,
        Instant createdAt,
        List<AllocationSummary> allocations) {

    public static ExpenseResponse from(Expense expense, List<ExpenseAllocation> allocations) {
        return new ExpenseResponse(expense.getId(), expense.getProjectId(), expense.getWorkId(),
                expense.getReceiptId(), expense.getType(), expense.getTitle(), expense.getAmount(),
                expense.getCurrency(), expense.getExpenseDate(), expense.getComment(), expense.getStatus(),
                expense.getCreatedAt(), allocations.stream().map(AllocationSummary::from).toList());
    }
}
