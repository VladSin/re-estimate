package by.restimate.expenses.infrastructure;

import by.restimate.expenses.domain.ExpenseAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface ExpenseAllocationRepository extends JpaRepository<ExpenseAllocation, UUID> {

    List<ExpenseAllocation> findAllByExpenseIdOrderByAmountDesc(UUID expenseId);

    boolean existsByExpenseIdAndWorkId(UUID expenseId, UUID workId);

    @Query("select coalesce(sum(a.amount), 0) from ExpenseAllocation a where a.expenseId = :expenseId")
    BigDecimal sumAmountByExpenseId(@Param("expenseId") UUID expenseId);
}
