package by.restimate.works.infrastructure;

import by.restimate.works.domain.Work;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WorkRepository extends JpaRepository<Work, UUID> {
    Optional<Work> findByIdAndProjectId(UUID id, UUID projectId);

    Page<Work> findAllByProjectIdOrderByCreatedAtDesc(UUID projectId, Pageable pageable);
}
