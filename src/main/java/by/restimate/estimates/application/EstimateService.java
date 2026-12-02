package by.restimate.estimates.application;

import by.restimate.common.api.NotFoundException;
import by.restimate.estimates.api.dto.EstimateItemResponse;
import by.restimate.estimates.api.dto.EstimateResponse;
import by.restimate.estimates.domain.Estimate;
import by.restimate.estimates.infrastructure.EstimateItemRepository;
import by.restimate.estimates.infrastructure.EstimateRepository;
import by.restimate.projects.application.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EstimateService {

    private final ProjectService projects;
    private final EstimateRepository estimates;
    private final EstimateItemRepository items;

    @Transactional(readOnly = true)
    public EstimateResponse get(UUID userId, UUID projectId) {
        projects.getOwned(projectId, userId);
        Estimate estimate = estimates.findByProjectId(projectId)
                .orElseThrow(() -> new NotFoundException("Estimate not found for this project"));
        List<EstimateItemResponse> lines = items.findAllByEstimateIdOrderByTitleAsc(estimate.getId())
                .stream()
                .map(EstimateItemResponse::from)
                .toList();
        return EstimateResponse.from(estimate, lines);
    }
}
