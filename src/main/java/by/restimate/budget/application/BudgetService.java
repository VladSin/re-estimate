package by.restimate.budget.application;

import by.restimate.budget.api.dto.BudgetResponse;
import by.restimate.expenses.infrastructure.ExpenseRepository;
import by.restimate.projects.application.ProjectService;
import by.restimate.projects.domain.Project;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BudgetService {

    private final ProjectService projects;
    private final ExpenseRepository expenses;

    @Transactional(readOnly = true)
    public BudgetResponse get(UUID userId, UUID projectId) {
        Project project = projects.getOwned(projectId, userId);
        BigDecimal spent = expenses.sumAmountByProjectId(projectId);
        BigDecimal budget = project.getBudgetAmount();
        BigDecimal remaining = budget == null ? null : budget.subtract(spent);

        Map<String, BigDecimal> byType = new LinkedHashMap<>();
        for (ExpenseRepository.TypeTotal total : expenses.sumAmountByType(projectId)) {
            byType.put(total.getType(), total.getTotal());
        }
        return new BudgetResponse(projectId, project.getCurrency(), budget, spent, remaining,
                expenses.countByProjectId(projectId), byType, Instant.now());
    }
}
