package by.restimate.expenses.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.math.BigDecimal;

@Entity
@Table(name = "expense_allocations")
@Getter
@Setter
@NoArgsConstructor
public class ExpenseAllocation {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "expense_id", nullable = false)
    private UUID expenseId;
    @Column(name = "work_id", nullable = false)
    private UUID workId;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
}
