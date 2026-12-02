package by.restimate.projects.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(name = "CreateProjectRequest", description = "Project creation payload")
public record CreateProjectRequest(
        @Schema(description = "Project name", example = "Apartment renovation")
        @NotBlank @Size(max = 160) String name,
        @Schema(description = "Optional project description", example = "Two-room apartment")
        @Size(max = 500) String description,
        @Schema(description = "Planned budget", example = "25000.00")
        @DecimalMin("0.00") BigDecimal budgetAmount,
        @Schema(description = "ISO-like three-letter currency code", example = "BYN")
        @Pattern(regexp = "[A-Z]{3}") String currency) {
}
