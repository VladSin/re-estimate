package by.restimate.documents.api.dto;

import by.restimate.documents.domain.LegalDocument;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(name = "LegalDocumentResponse", description = "Published legal document version")
public record LegalDocumentResponse(
        UUID id,
        String documentType,
        String version,
        String contentSha256,
        Instant publishedAt) {

    public static LegalDocumentResponse from(LegalDocument document) {
        return new LegalDocumentResponse(document.getId(), document.getDocumentType(), document.getVersion(),
                document.getContentSha256(), document.getPublishedAt());
    }
}
