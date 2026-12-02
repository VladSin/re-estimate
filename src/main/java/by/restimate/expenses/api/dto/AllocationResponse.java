package by.restimate.expenses.api.dto;

import by.restimate.expenses.domain.ExpenseAllocation;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(name = "AllocationResponse", description = "Created allocation with the resulting expense totals")
public record AllocationResponse(
        UUID id,
        UUID expenseId,
        UUID workId,
        BigDecimal amount,
        BigDecimal allocatedTotal,
        BigDecimal unallocatedAmount) {

    public static AllocationResponse from(ExpenseAllocation allocation, BigDecimal allocatedTotal,
                                          BigDecimal unallocatedAmount) {
        return new AllocationResponse(allocation.getId(), allocation.getExpenseId(), allocation.getWorkId(),
                allocation.getAmount(), allocatedTotal, unallocatedAmount);
    }
}
