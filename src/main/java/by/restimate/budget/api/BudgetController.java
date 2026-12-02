package by.restimate.budget.api;

import by.restimate.budget.api.dto.BudgetResponse;
import by.restimate.budget.application.BudgetService;
import by.restimate.common.api.ApiError;
import by.restimate.common.security.AuthenticatedUser;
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
@RequestMapping("/api/v1/projects/{projectId}/budget")
@RequiredArgsConstructor
@Tag(name = "Budget", description = "Planned budget versus actual spend")
@SecurityRequirement(name = "bearerAuth")
public class BudgetController {

    private final BudgetService service;

    @GetMapping
    @Operation(summary = "Get the live budget dashboard of an owned project",
            description = "Aggregates confirmed expenses with BigDecimal. remainingAmount is null when no budget is set.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Budget summary",
                    content = @Content(schema = @Schema(implementation = BudgetResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project not found or not owned by the caller",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public BudgetResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId) {
        return service.get(AuthenticatedUser.id(jwt), projectId);
    }
}
