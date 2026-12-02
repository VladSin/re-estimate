package by.restimate.works.api.dto;

import by.restimate.works.domain.Work;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(name = "WorkResponse", description = "Project work item")
public record WorkResponse(
        UUID id,
        UUID projectId,
        UUID categoryId,
        String name,
        String description,
        String status,
        BigDecimal plannedAmount,
        Instant createdAt) {

    public static WorkResponse from(Work work) {
        return new WorkResponse(work.getId(), work.getProjectId(), work.getCategoryId(), work.getName(),
                work.getDescription(), work.getStatus(), work.getPlannedAmount(), work.getCreatedAt());
    }
}
