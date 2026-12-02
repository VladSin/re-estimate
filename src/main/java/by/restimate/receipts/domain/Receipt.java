package by.restimate.receipts.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.*;
import java.time.*;
import java.math.BigDecimal;

@Entity
@Table(name = "receipts")
@Getter
@Setter
@NoArgsConstructor
public class Receipt {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "project_id", nullable = false)
    private UUID projectId;
    @Column(name = "uploaded_by", nullable = false)
    private UUID uploadedBy;
    @Column(name = "storage_key", nullable = false, unique = true, length = 100)
    private String storageKey;
    @Column(name = "original_filename", nullable = false)
    private String originalFilename;
    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;
    @Column(name = "file_size", nullable = false)
    private long fileSize;
    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;
    @Column(length = 180)
    private String merchant;
    @Column(name = "receipt_date")
    private LocalDate receiptDate;
    @Column(name = "receipt_number", length = 100)
    private String receiptNumber;
    @Column(name = "total_amount", precision = 14, scale = 2)
    private BigDecimal totalAmount;
    @Column(nullable = false, length = 24)
    private String status = "UPLOADED";
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
}
