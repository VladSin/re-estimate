package by.restimate.expenses.infrastructure;

import by.restimate.expenses.domain.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    Page<Expense> findAllByProjectIdOrderByExpenseDateDescCreatedAtDesc(UUID projectId, Pageable pageable);

    Optional<Expense> findByIdAndProjectId(UUID id, UUID projectId);

    Optional<Expense> findByReceiptId(UUID receiptId);

    List<Expense> findAllByReceiptIdIn(Collection<UUID> receiptIds);

    @Query("select coalesce(sum(e.amount), 0) from Expense e where e.projectId = :projectId")
    BigDecimal sumAmountByProjectId(@Param("projectId") UUID projectId);

    long countByProjectId(UUID projectId);

    @Query("select e.type as type, coalesce(sum(e.amount), 0) as total "
            + "from Expense e where e.projectId = :projectId group by e.type")
    List<TypeTotal> sumAmountByType(@Param("projectId") UUID projectId);

    interface TypeTotal {
        String getType();

        BigDecimal getTotal();
    }
}
