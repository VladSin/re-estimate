package by.restimate.receipts.infrastructure;

import by.restimate.receipts.domain.ReceiptItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface ReceiptItemRepository extends JpaRepository<ReceiptItem, UUID> {
    List<ReceiptItem> findAllByReceiptIdOrderByDescriptionAsc(UUID receiptId);

    List<ReceiptItem> findAllByReceiptIdInOrderByDescriptionAsc(Collection<UUID> receiptIds);
}
