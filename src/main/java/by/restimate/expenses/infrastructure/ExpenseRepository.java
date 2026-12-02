package by.restimate.expenses.infrastructure;

import by.restimate.expenses.domain.Expense;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {
    List<Expense> findAllByProjectIdOrderByExpenseDateDesc(UUID projectId);
}
