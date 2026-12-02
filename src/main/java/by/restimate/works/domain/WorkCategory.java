package by.restimate.works.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "work_categories")
@Getter
@Setter
@NoArgsConstructor
public class WorkCategory {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "project_id", nullable = false)
    private UUID projectId;
    @Column(nullable = false, length = 120)
    private String name;
    @Column(name = "display_order", nullable = false)
    private int displayOrder;
}
