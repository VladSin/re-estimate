package by.restimate.estimates.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.math.BigDecimal;

@Entity
@Table(name = "estimate_items")
@Getter
@Setter
@NoArgsConstructor
public class EstimateItem {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "estimate_id", nullable = false)
    private UUID estimateId;
    @Column(name = "work_id", nullable = false)
    private UUID workId;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal plannedAmount;
    @Column(nullable = false)
    private boolean selected = true;
}
