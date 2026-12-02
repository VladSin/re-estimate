package by.restimate.subscriptions.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.time.Instant;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
@NoArgsConstructor
public class Subscription {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "plan_id", nullable = false)
    private UUID planId;
    @Column(nullable = false, length = 20)
    private String status = "FREE";
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt = Instant.now();
    @Column(name = "ends_at")
    private Instant endsAt;
}
