package by.restimate.projects.infrastructure;

import by.restimate.projects.domain.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    Page<Project> findAllByOwnerUserIdOrderByCreatedAtDesc(UUID ownerUserId, Pageable pageable);

    Optional<Project> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);
}
