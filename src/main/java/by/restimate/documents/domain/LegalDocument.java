package by.restimate.documents.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.time.Instant;

@Entity
@Table(name = "legal_documents", uniqueConstraints = @UniqueConstraint(columnNames = {"document_type", "version"}))
@Getter
@Setter
@NoArgsConstructor
public class LegalDocument {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "document_type", nullable = false, length = 40)
    private String documentType;
    @Column(nullable = false, length = 30)
    private String version;
    @Column(name = "content_sha256", nullable = false, length = 64)
    private String contentSha256;
    @Column(nullable = false)
    private boolean active;
    @Column(name = "published_at", nullable = false)
    private Instant publishedAt = Instant.now();
}
