package by.restimate.estimates.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.time.Instant;
import java.math.BigDecimal;

@Entity
@Table(name = "estimates")
@Getter
@Setter
@NoArgsConstructor
public class Estimate {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "project_id", nullable = false, unique = true)
    private UUID projectId;
    @Column(nullable = false, length = 20)
    private String status = "DRAFT";
    @Column(name = "planned_total", nullable = false, precision = 14, scale = 2)
    private BigDecimal plannedTotal = BigDecimal.ZERO;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();
}
