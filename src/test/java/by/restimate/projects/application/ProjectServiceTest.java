package by.restimate.projects.application;

import by.restimate.common.api.BadRequestException;
import by.restimate.common.api.NotFoundException;
import by.restimate.estimates.domain.Estimate;
import by.restimate.estimates.infrastructure.EstimateRepository;
import by.restimate.projects.api.dto.CreateProjectRequest;
import by.restimate.projects.api.dto.UpdateProjectRequest;
import by.restimate.projects.domain.Project;
import by.restimate.projects.domain.ProjectStatus;
import by.restimate.projects.infrastructure.ProjectMembershipRepository;
import by.restimate.projects.infrastructure.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projects;
    @Mock
    private ProjectMembershipRepository memberships;
    @Mock
    private EstimateRepository estimates;

    @InjectMocks
    private ProjectService service;

    @Test
    void createPersistsOwnerMembershipAndEmptyEstimate() {
        UUID userId = UUID.randomUUID();
        when(projects.save(any(Project.class))).thenAnswer(invocation -> {
            Project project = invocation.getArgument(0);
            project.setId(UUID.randomUUID());
            return project;
        });

        Project project = service.create(userId,
                new CreateProjectRequest(" Apartment ", "desc", new BigDecimal("1000.00"), null));

        assertThat(project.getName()).isEqualTo("Apartment");
        assertThat(project.getOwnerUserId()).isEqualTo(userId);
        assertThat(project.getCurrency()).isEqualTo("BYN");
        verify(memberships).save(any());
        ArgumentCaptor<Estimate> estimate = ArgumentCaptor.forClass(Estimate.class);
        verify(estimates).save(estimate.capture());
        assertThat(estimate.getValue().getProjectId()).isEqualTo(project.getId());
        assertThat(estimate.getValue().getPlannedTotal()).isEqualByComparingTo("0");
    }

    @Test
    void updateRejectsEmptyPayload() {
        assertThatThrownBy(() -> service.update(UUID.randomUUID(), UUID.randomUUID(),
                new UpdateProjectRequest(null, null, null, null, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void updateRejectsBlankName() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        when(projects.findByIdAndOwnerUserId(projectId, userId)).thenReturn(Optional.of(new Project()));

        assertThatThrownBy(() -> service.update(userId, projectId,
                new UpdateProjectRequest("  ", null, null, null, null)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Project name must not be blank");
    }

    @Test
    void updateAppliesPartialChanges() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        Project project = new Project();
        project.setId(projectId);
        project.setName("Old");
        project.setCurrency("BYN");
        when(projects.findByIdAndOwnerUserId(projectId, userId)).thenReturn(Optional.of(project));

        Project updated = service.update(userId, projectId,
                new UpdateProjectRequest("New", "desc", new BigDecimal("500.00"), "USD", ProjectStatus.ARCHIVED));

        assertThat(updated.getName()).isEqualTo("New");
        assertThat(updated.getDescription()).isEqualTo("desc");
        assertThat(updated.getBudgetAmount()).isEqualByComparingTo("500.00");
        assertThat(updated.getCurrency()).isEqualTo("USD");
        assertThat(updated.getStatus()).isEqualTo("ARCHIVED");
    }

    @Test
    void getOwnedHidesForeignProject() {
        UUID userId = UUID.randomUUID();
        UUID projectId = UUID.randomUUID();
        when(projects.findByIdAndOwnerUserId(projectId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getOwned(projectId, userId))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Project not found");
    }
}
