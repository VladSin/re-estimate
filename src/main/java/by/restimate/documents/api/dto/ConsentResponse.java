package by.restimate.documents.api.dto;

import by.restimate.documents.domain.UserConsent;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(name = "ConsentResponse", description = "Recorded consent evidence")
public record ConsentResponse(
        UUID id,
        UUID legalDocumentId,
        String consentType,
        boolean granted,
        Instant recordedAt) {

    public static ConsentResponse from(UserConsent consent) {
        return new ConsentResponse(consent.getId(), consent.getLegalDocumentId(), consent.getConsentType(),
                consent.isGranted(), consent.getRecordedAt());
    }
}
