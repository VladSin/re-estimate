package by.restimate.expenses.api;

import by.restimate.common.api.ApiError;
import by.restimate.common.api.PageResponse;
import by.restimate.common.security.AuthenticatedUser;
import by.restimate.expenses.api.dto.AllocationRequest;
import by.restimate.expenses.api.dto.AllocationResponse;
import by.restimate.expenses.api.dto.CreateExpenseRequest;
import by.restimate.expenses.api.dto.ExpenseResponse;
import by.restimate.expenses.application.ExpenseService;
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
@RequestMapping("/api/v1/projects/{projectId}/expenses")
@RequiredArgsConstructor
@Tag(name = "Expenses", description = "Actual project expenses and work allocations")
@SecurityRequirement(name = "bearerAuth")
public class ExpenseController {

    private final ExpenseService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an expense",
            description = "The work item, when supplied, must belong to the same project. "
                    + "The expense currency defaults to and must match the project currency.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Expense created",
                    content = @Content(schema = @Schema(implementation = ExpenseResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project or work not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "422", description = "Currency mismatch or invalid amount",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ExpenseResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId,
                                  @Valid @RequestBody CreateExpenseRequest request) {
        var expense = service.create(AuthenticatedUser.id(jwt), projectId, request);
        return service.response(expense, false);
    }

    @GetMapping
    @Operation(summary = "List expenses of an owned project")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of expenses"),
            @ApiResponse(responseCode = "400", description = "Invalid pagination parameters",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public PageResponse<ExpenseResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID projectId,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size, at most 100") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(AuthenticatedUser.id(jwt), projectId, page, size);
    }

    @GetMapping("/{expenseId}")
    @Operation(summary = "Get a single expense with its allocations")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expense found",
                    content = @Content(schema = @Schema(implementation = ExpenseResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project or expense not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ExpenseResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId,
                               @PathVariable UUID expenseId) {
        return service.get(AuthenticatedUser.id(jwt), projectId, expenseId);
    }

    @PostMapping("/{expenseId}/allocations")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Allocate part of an expense to a work item",
            description = "Allocations cannot exceed the expense amount and a work item can be used only once per expense.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Allocation created",
                    content = @Content(schema = @Schema(implementation = AllocationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project, expense or work not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Work item already allocated",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "422", description = "Allocation exceeds the expense amount",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public AllocationResponse allocate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId,
                                       @PathVariable UUID expenseId,
                                       @Valid @RequestBody AllocationRequest request) {
        return service.allocate(AuthenticatedUser.id(jwt), projectId, expenseId, request);
    }
}
