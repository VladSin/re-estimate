package by.restimate.projects.infrastructure;

import by.restimate.projects.domain.Project;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    List<Project> findAllByOwnerUserIdOrderByCreatedAtDesc(UUID ownerUserId);

    Optional<Project> findByIdAndOwnerUserId(UUID id, UUID ownerUserId);
}
