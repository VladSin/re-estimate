package by.restimate.works.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.math.BigDecimal;

@Entity
@Table(name = "planned_works")
@Getter
@Setter
@NoArgsConstructor
public class PlannedWork {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "project_id", nullable = false)
    private UUID projectId;
    @Column(name = "work_id", nullable = false)
    private UUID workId;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal plannedAmount;
    @Column(nullable = false)
    private boolean selected;
}
