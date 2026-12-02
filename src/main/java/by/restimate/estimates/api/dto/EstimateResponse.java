package by.restimate.estimates.api.dto;

import by.restimate.estimates.domain.Estimate;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(name = "EstimateResponse", description = "Project estimate with planned lines")
public record EstimateResponse(
        UUID id,
        UUID projectId,
        String status,
        BigDecimal plannedTotal,
        Instant updatedAt,
        List<EstimateItemResponse> items) {

    public static EstimateResponse from(Estimate estimate, List<EstimateItemResponse> items) {
        return new EstimateResponse(estimate.getId(), estimate.getProjectId(), estimate.getStatus(),
                estimate.getPlannedTotal(), estimate.getUpdatedAt(), items);
    }
}
