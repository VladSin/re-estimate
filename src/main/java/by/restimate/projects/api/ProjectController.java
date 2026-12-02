package by.restimate.projects.api;

import by.restimate.projects.application.ProjectService;
import by.restimate.projects.domain.Project;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService service;

    public record CreateRequest(@NotBlank @Size(max = 160) String name, @Size(max = 500) String description,
                                @DecimalMin("0.00") BigDecimal budgetAmount,
                                @Pattern(regexp = "[A-Z]{3}") String currency) {
    }

    @PostMapping
    public Project create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody CreateRequest r) {
        return service.create(UUID.fromString(jwt.getSubject()), new ProjectService.CreateProject(r.name(), r.description(), r.budgetAmount(), r.currency()));
    }

    @GetMapping
    public List<Project> list(@AuthenticationPrincipal Jwt jwt) {
        return service.list(UUID.fromString(jwt.getSubject()));
    }

    @GetMapping("/{id}")
    public Project get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return service.getOwned(id, UUID.fromString(jwt.getSubject()));
    }
}
