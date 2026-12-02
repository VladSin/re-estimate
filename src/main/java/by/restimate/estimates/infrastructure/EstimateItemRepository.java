package by.restimate.estimates.infrastructure;

import by.restimate.estimates.domain.EstimateItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EstimateItemRepository extends JpaRepository<EstimateItem, UUID> {
    List<EstimateItem> findAllByEstimateIdOrderByTitleAsc(UUID estimateId);
}
