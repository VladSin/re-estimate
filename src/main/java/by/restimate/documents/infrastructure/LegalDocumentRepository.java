package by.restimate.documents.infrastructure;

import by.restimate.documents.domain.LegalDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, UUID> {
    List<LegalDocument> findAllByActiveTrueOrderByDocumentTypeAscPublishedAtDesc();

    List<LegalDocument> findAllByActiveTrueAndDocumentTypeOrderByPublishedAtDesc(String documentType);

    Optional<LegalDocument> findByIdAndActiveTrue(UUID id);
}
