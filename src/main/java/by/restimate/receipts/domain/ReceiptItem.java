package by.restimate.receipts.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;
import java.math.BigDecimal;

@Entity
@Table(name = "receipt_items")
@Getter
@Setter
@NoArgsConstructor
public class ReceiptItem {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "receipt_id", nullable = false)
    private UUID receiptId;
    @Column(nullable = false, length = 240)
    private String description;
    @Column(precision = 12, scale = 3)
    private BigDecimal quantity;
    @Column(name = "unit_price", precision = 14, scale = 2)
    private BigDecimal unitPrice;
    @Column(name = "line_total", precision = 14, scale = 2)
    private BigDecimal lineTotal;
    @Column(name = "suggested_category", length = 40)
    private String suggestedCategory;
    @Column(name = "confidence", precision = 5, scale = 4)
    private BigDecimal confidence;
}
