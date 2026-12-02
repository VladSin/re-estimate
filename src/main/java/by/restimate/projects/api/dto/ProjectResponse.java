package by.restimate.projects.api.dto;

import by.restimate.projects.domain.Project;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(name = "ProjectResponse", description = "Project representation")
public record ProjectResponse(
        UUID id,
        String name,
        String description,
        String currency,
        BigDecimal budgetAmount,
        String status,
        Instant createdAt) {

    public static ProjectResponse from(Project project) {
        return new ProjectResponse(project.getId(), project.getName(), project.getDescription(),
                project.getCurrency(), project.getBudgetAmount(), project.getStatus(), project.getCreatedAt());
    }
}
