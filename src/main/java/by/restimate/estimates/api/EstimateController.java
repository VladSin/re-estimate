package by.restimate.estimates.api;

import by.restimate.common.api.ApiError;
import by.restimate.common.security.AuthenticatedUser;
import by.restimate.estimates.api.dto.EstimateResponse;
import by.restimate.estimates.application.EstimateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/estimate")
@RequiredArgsConstructor
@Tag(name = "Estimates", description = "Planned project estimate")
@SecurityRequirement(name = "bearerAuth")
public class EstimateController {

    private final EstimateService service;

    @GetMapping
    @Operation(summary = "Get the estimate of an owned project",
            description = "Every project receives an empty DRAFT estimate when it is created.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Estimate",
                    content = @Content(schema = @Schema(implementation = EstimateResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project or estimate not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public EstimateResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId) {
        return service.get(AuthenticatedUser.id(jwt), projectId);
    }
}
