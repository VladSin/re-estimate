package by.restimate.projects.infrastructure;

import by.restimate.projects.domain.ProjectMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, UUID> {
    Optional<ProjectMembership> findByProjectIdAndUserId(UUID projectId, UUID userId);
}
