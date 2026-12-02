package by.restimate.projects.application;

import by.restimate.projects.domain.*;
import by.restimate.projects.infrastructure.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepository projects;
    private final ProjectMembershipRepository memberships;

    public record CreateProject(String name, String description, BigDecimal budgetAmount, String currency) {
    }

    @Transactional
    public Project create(UUID userId, CreateProject r) {
        Project p = new Project();
        p.setOwnerUserId(userId);
        p.setName(r.name().trim());
        p.setDescription(r.description());
        p.setBudgetAmount(r.budgetAmount());
        p.setCurrency(r.currency() == null ? "BYN" : r.currency());
        projects.save(p);
        ProjectMembership m = new ProjectMembership();
        m.setProjectId(p.getId());
        m.setUserId(userId);
        m.setRole("OWNER");
        memberships.save(m);
        return p;
    }

    @Transactional(readOnly = true)
    public List<Project> list(UUID userId) {
        return projects.findAllByOwnerUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public Project getOwned(UUID projectId, UUID userId) {
        return projects.findByIdAndOwnerUserId(projectId, userId).orElseThrow(() -> new NoSuchElementException("Project not found"));
    }
}
