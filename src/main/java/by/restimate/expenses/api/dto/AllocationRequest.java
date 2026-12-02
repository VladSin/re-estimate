package by.restimate.expenses.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(name = "AllocationRequest", description = "Allocate part of an expense to a work item")
public record AllocationRequest(
        @Schema(description = "Work item of the same project", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @NotNull UUID workId,
        @Schema(description = "Positive allocated amount", example = "500.00")
        @NotNull @DecimalMin("0.01") BigDecimal amount) {
}
