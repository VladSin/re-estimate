package by.restimate.receipts.infrastructure;

import by.restimate.receipts.domain.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface ReceiptRepository extends JpaRepository<Receipt, UUID> {
    List<Receipt> findAllByProjectIdOrderByCreatedAtDesc(UUID projectId);
}
