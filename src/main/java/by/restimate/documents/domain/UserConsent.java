package by.restimate.documents.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.time.Instant;

@Entity
@Table(name = "user_consents")
@Getter
@Setter
@NoArgsConstructor
public class UserConsent {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(name = "legal_document_id", nullable = false)
    private UUID legalDocumentId;
    @Column(name = "consent_type", nullable = false, length = 40)
    private String consentType;
    @Column(nullable = false)
    private boolean granted;
    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();
    @Column(name = "ip_hash", length = 64)
    private String ipHash;
    @Column(name = "user_agent", length = 500)
    private String userAgent;
}
