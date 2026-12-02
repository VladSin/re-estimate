package by.restimate.estimates.api.dto;

import by.restimate.estimates.domain.EstimateItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(name = "EstimateItemResponse", description = "Planned estimate line")
public record EstimateItemResponse(
        UUID id,
        UUID workId,
        String title,
        BigDecimal plannedAmount,
        boolean selected) {

    public static EstimateItemResponse from(EstimateItem item) {
        return new EstimateItemResponse(item.getId(), item.getWorkId(), item.getTitle(),
                item.getPlannedAmount(), item.isSelected());
    }
}
