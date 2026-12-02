package by.restimate.audit.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.time.Instant;

@Entity
@Table(name = "audit_events")
@Getter
@Setter
@NoArgsConstructor
public class AuditEvent {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "actor_user_id")
    private UUID actorUserId;
    @Column(name = "aggregate_type", nullable = false, length = 60)
    private String aggregateType;
    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;
    @Column(name = "action", nullable = false, length = 80)
    private String action;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
