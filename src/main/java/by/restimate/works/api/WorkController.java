package by.restimate.works.api;

import by.restimate.common.api.ApiError;
import by.restimate.common.api.PageResponse;
import by.restimate.common.security.AuthenticatedUser;
import by.restimate.works.api.dto.WorkResponse;
import by.restimate.works.application.WorkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/works")
@RequiredArgsConstructor
@Tag(name = "Works", description = "Project work catalogue")
@SecurityRequirement(name = "bearerAuth")
public class WorkController {

    private final WorkService service;

    @GetMapping
    @Operation(summary = "List works of an owned project")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of works"),
            @ApiResponse(responseCode = "400", description = "Invalid pagination parameters",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project not found or not owned by the caller",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public PageResponse<WorkResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID projectId,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size, at most 100") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(AuthenticatedUser.id(jwt), projectId, page, size);
    }
}
