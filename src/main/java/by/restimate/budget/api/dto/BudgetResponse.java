package by.restimate.budget.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Schema(name = "BudgetResponse", description = "Live budget versus actual spend for a project")
public record BudgetResponse(
        UUID projectId,
        String currency,
        BigDecimal budgetAmount,
        BigDecimal spentAmount,
        BigDecimal remainingAmount,
        long expenseCount,
        Map<String, BigDecimal> spentByType,
        Instant calculatedAt) {
}
