package by.restimate.expenses.api;

import by.restimate.expenses.application.ExpenseService;
import by.restimate.expenses.domain.Expense;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/expenses")
@RequiredArgsConstructor
public class ExpenseController {
    private final ExpenseService service;

    public record CreateRequest(UUID workId,
                                @Pattern(regexp = "MATERIAL|WORK|OTHER") String type,
                                @NotBlank @Size(max = 180) String title,
                                @NotNull @DecimalMin("0.01") BigDecimal amount,
                                @Pattern(regexp = "[A-Z]{3}") String currency,
                                LocalDate expenseDate,
                                @Size(max = 1000) String comment) {
    }

    @PostMapping
    public Expense create(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId, @Valid @RequestBody CreateRequest r) {
        return service.create(UUID.fromString(jwt.getSubject()), projectId, new ExpenseService.CreateExpense(r.workId(), r.type(), r.title(), r.amount(), r.currency(), r.expenseDate(), r.comment()));
    }

    @GetMapping
    public List<Expense> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId) {
        return service.list(UUID.fromString(jwt.getSubject()), projectId);
    }
}
