package by.restimate.projects.api;

import by.restimate.common.api.ApiError;
import by.restimate.common.api.PageResponse;
import by.restimate.common.security.AuthenticatedUser;
import by.restimate.projects.api.dto.CreateProjectRequest;
import by.restimate.projects.api.dto.ProjectResponse;
import by.restimate.projects.api.dto.UpdateProjectRequest;
import by.restimate.projects.application.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
@Tag(name = "Projects", description = "Owner-scoped repair projects")
@SecurityRequirement(name = "bearerAuth")
public class ProjectController {

    private final ProjectService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a project",
            description = "Creates a project owned by the authenticated user and initializes an empty estimate.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Project created",
                    content = @Content(schema = @Schema(implementation = ProjectResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ProjectResponse create(@AuthenticationPrincipal Jwt jwt,
                                  @Valid @RequestBody CreateProjectRequest request) {
        return ProjectResponse.from(service.create(AuthenticatedUser.id(jwt), request));
    }

    @GetMapping
    @Operation(summary = "List owned projects, newest first")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of projects"),
            @ApiResponse(responseCode = "400", description = "Invalid pagination parameters",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public PageResponse<ProjectResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size, at most 100") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return PageResponse.from(service.list(AuthenticatedUser.id(jwt), page, size), ProjectResponse::from);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an owned project")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Project found",
                    content = @Content(schema = @Schema(implementation = ProjectResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project not found or not owned by the caller",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ProjectResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) {
        return ProjectResponse.from(service.getOwned(id, AuthenticatedUser.id(jwt)));
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update an owned project",
            description = "Partial update. At least one field must be provided. Use status ARCHIVED to close the project without deleting data.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Project updated",
                    content = @Content(schema = @Schema(implementation = ProjectResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error or empty update",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project not found or not owned by the caller",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ProjectResponse update(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id,
                                  @Valid @RequestBody UpdateProjectRequest request) {
        return ProjectResponse.from(service.update(AuthenticatedUser.id(jwt), id, request));
    }
}
