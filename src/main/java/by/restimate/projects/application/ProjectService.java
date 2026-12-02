package by.restimate.projects.application;

import by.restimate.common.api.BadRequestException;
import by.restimate.common.api.NotFoundException;
import by.restimate.estimates.domain.Estimate;
import by.restimate.estimates.infrastructure.EstimateRepository;
import by.restimate.projects.api.dto.CreateProjectRequest;
import by.restimate.projects.api.dto.UpdateProjectRequest;
import by.restimate.projects.domain.Project;
import by.restimate.projects.domain.ProjectMembership;
import by.restimate.projects.infrastructure.ProjectMembershipRepository;
import by.restimate.projects.infrastructure.ProjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProjectService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProjectRepository projects;
    private final ProjectMembershipRepository memberships;
    private final EstimateRepository estimates;

    @Transactional
    public Project create(UUID userId, CreateProjectRequest request) {
        Project project = new Project();
        project.setOwnerUserId(userId);
        project.setName(request.name().trim());
        project.setDescription(request.description());
        project.setBudgetAmount(request.budgetAmount());
        project.setCurrency(request.currency() == null ? "BYN" : request.currency());
        projects.save(project);

        ProjectMembership membership = new ProjectMembership();
        membership.setProjectId(project.getId());
        membership.setUserId(userId);
        membership.setRole("OWNER");
        memberships.save(membership);

        Estimate estimate = new Estimate();
        estimate.setProjectId(project.getId());
        estimate.setStatus("DRAFT");
        estimate.setPlannedTotal(BigDecimal.ZERO);
        estimates.save(estimate);
        return project;
    }

    @Transactional(readOnly = true)
    public Page<Project> list(UUID userId, int page, int size) {
        return projects.findAllByOwnerUserIdOrderByCreatedAtDesc(userId,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE)));
    }

    @Transactional(readOnly = true)
    public Project getOwned(UUID projectId, UUID userId) {
        return projects.findByIdAndOwnerUserId(projectId, userId)
                .orElseThrow(() -> new NotFoundException("Project not found"));
    }

    @Transactional
    public Project update(UUID userId, UUID projectId, UpdateProjectRequest request) {
        if (request.name() == null && request.description() == null && request.budgetAmount() == null
                && request.currency() == null && request.status() == null) {
            throw new BadRequestException("At least one project field must be provided");
        }
        Project project = getOwned(projectId, userId);
        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new BadRequestException("Project name must not be blank");
            }
            project.setName(request.name().trim());
        }
        if (request.description() != null) {
            project.setDescription(request.description());
        }
        if (request.budgetAmount() != null) {
            project.setBudgetAmount(request.budgetAmount());
        }
        if (request.currency() != null) {
            project.setCurrency(request.currency());
        }
        if (request.status() != null) {
            project.setStatus(request.status().name());
        }
        return project;
    }
}
