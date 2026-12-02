package by.restimate.expenses.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.*;
import java.math.BigDecimal;
import java.time.*;

@Entity
@Table(name = "expenses")
@Getter
@Setter
@NoArgsConstructor
public class Expense {
    @Id
    @GeneratedValue
    private UUID id;
    @Column(name = "project_id", nullable = false)
    private UUID projectId;
    @Column(name = "created_by", nullable = false)
    private UUID createdBy;
    @Column(name = "work_id")
    private UUID workId;
    @Column(name = "receipt_id")
    private UUID receiptId;
    @Column(nullable = false, length = 20)
    private String type;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false, length = 3)
    private String currency = "BYN";
    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;
    @Column(length = 1000)
    private String comment;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();
    @Column(nullable = false, length = 20)
    private String status = "CONFIRMED";
}
