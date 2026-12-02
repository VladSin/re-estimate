package by.restimate.receipts.api.dto;

import by.restimate.expenses.domain.ExpenseType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(name = "ConfirmReceiptRequest",
        description = "Optional corrections applied during confirmation. The receipt total may be supplied here "
                + "when OCR did not provide one.")
public record ConfirmReceiptRequest(
        @Schema(description = "Corrected receipt total", example = "125.40")
        @DecimalMin("0.01") BigDecimal totalAmount,
        @Schema(description = "Corrected merchant name", example = "Green Market")
        @Size(max = 180) String merchant,
        @Schema(description = "Corrected receipt date", example = "2026-12-01")
        LocalDate receiptDate,
        @Schema(description = "Expense category, defaults to OTHER", example = "MATERIAL")
        ExpenseType type,
        @Schema(description = "Optional work item of the same project")
        UUID workId,
        @Schema(description = "Optional expense comment")
        @Size(max = 1000) String comment) {
}
