package by.restimate.projects.api.dto;

import by.restimate.projects.domain.ProjectStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(name = "UpdateProjectRequest", description = "Partial project update; at least one field is required")
public record UpdateProjectRequest(
        @Schema(description = "New project name", example = "Apartment renovation")
        @Size(max = 160) String name,
        @Schema(description = "New description", example = "Updated description")
        @Size(max = 500) String description,
        @Schema(description = "New budget", example = "30000.00")
        @DecimalMin("0.00") BigDecimal budgetAmount,
        @Schema(description = "New currency", example = "BYN")
        @Pattern(regexp = "[A-Z]{3}") String currency,
        @Schema(description = "Project lifecycle status", example = "ARCHIVED")
        ProjectStatus status) {
}
