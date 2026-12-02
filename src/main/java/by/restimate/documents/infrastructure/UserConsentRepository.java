package by.restimate.documents.infrastructure;

import by.restimate.documents.domain.UserConsent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface UserConsentRepository extends JpaRepository<UserConsent, UUID> {
    List<UserConsent> findAllByUserIdOrderByRecordedAtDesc(UUID userId);
}
