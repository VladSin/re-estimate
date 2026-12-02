package by.restimate.works.infrastructure;

import by.restimate.works.domain.Work;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface WorkRepository extends JpaRepository<Work, UUID> {
    Optional<Work> findByIdAndProjectId(UUID id, UUID projectId);
}
