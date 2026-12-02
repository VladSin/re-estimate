package by.restimate.expenses.api.dto;

import by.restimate.expenses.domain.ExpenseType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(name = "CreateExpenseRequest", description = "Actual expense payload")
public record CreateExpenseRequest(
        @Schema(description = "Optional work item of the same project", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        UUID workId,
        @Schema(description = "Expense category", example = "MATERIAL")
        @NotNull ExpenseType type,
        @Schema(description = "Human-readable title", example = "Ceramic tiles")
        @NotBlank @Size(max = 180) String title,
        @Schema(description = "Positive amount", example = "1250.00")
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @Schema(description = "Currency; must match the project currency when provided", example = "BYN")
        @Pattern(regexp = "[A-Z]{3}") String currency,
        @Schema(description = "Business date; defaults to today", example = "2026-12-02")
        LocalDate expenseDate,
        @Schema(description = "Optional comment", example = "Bought at the local market")
        @Size(max = 1000) String comment) {
}
