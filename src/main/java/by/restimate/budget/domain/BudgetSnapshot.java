package by.restimate.budget.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.time.Instant;
import java.math.BigDecimal;

@Entity
@Table(name = "budget_snapshots")
@Getter
@Setter
@NoArgsConstructor
public class BudgetSnapshot {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "project_id", nullable = false)
    private UUID projectId;
    @Column(name = "budget_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal budgetAmount;
    @Column(name = "spent_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal spentAmount;
    @Column(name = "captured_at", nullable = false)
    private Instant capturedAt = Instant.now();
}
