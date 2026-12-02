package by.restimate.works.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "works")
@Getter
@Setter
@NoArgsConstructor
public class Work {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "project_id", nullable = false)
    private UUID projectId;
    @Column(name = "category_id")
    private UUID categoryId;
    @Column(nullable = false, length = 180)
    private String name;
    @Column(length = 1000)
    private String description;
    @Column(nullable = false, length = 20)
    private String status = "PLANNED";
    @Column(name = "planned_amount", precision = 14, scale = 2)
    private BigDecimal plannedAmount;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
