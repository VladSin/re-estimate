package by.restimate.receipts.infrastructure;

import by.restimate.receipts.domain.Receipt;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ReceiptRepository extends JpaRepository<Receipt, UUID> {

    Page<Receipt> findAllByProjectIdOrderByCreatedAtDesc(UUID projectId, Pageable pageable);

    Optional<Receipt> findByIdAndProjectId(UUID id, UUID projectId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Receipt r where r.id = :id and r.projectId = :projectId")
    Optional<Receipt> findByIdAndProjectIdForUpdate(@Param("id") UUID id, @Param("projectId") UUID projectId);
}
