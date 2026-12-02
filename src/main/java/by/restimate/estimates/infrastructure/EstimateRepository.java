package by.restimate.estimates.infrastructure;

import by.restimate.estimates.domain.Estimate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EstimateRepository extends JpaRepository<Estimate, UUID> {
    Optional<Estimate> findByProjectId(UUID projectId);
}
