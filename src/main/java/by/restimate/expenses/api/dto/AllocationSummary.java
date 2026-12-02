package by.restimate.expenses.api.dto;

import by.restimate.expenses.domain.ExpenseAllocation;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(name = "AllocationSummary", description = "Expense amount allocated to a work item")
public record AllocationSummary(
        UUID id,
        UUID workId,
        BigDecimal amount) {

    public static AllocationSummary from(ExpenseAllocation allocation) {
        return new AllocationSummary(allocation.getId(), allocation.getWorkId(), allocation.getAmount());
    }
}
