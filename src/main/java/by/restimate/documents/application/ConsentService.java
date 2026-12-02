package by.restimate.documents.application;

import by.restimate.common.api.NotFoundException;
import by.restimate.documents.api.dto.ConsentRequest;
import by.restimate.documents.api.dto.ConsentResponse;
import by.restimate.documents.domain.LegalDocument;
import by.restimate.documents.domain.UserConsent;
import by.restimate.documents.infrastructure.LegalDocumentRepository;
import by.restimate.documents.infrastructure.UserConsentRepository;
import by.restimate.identity.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ConsentService {

    private final UserRepository users;
    private final LegalDocumentRepository documents;
    private final UserConsentRepository consents;

    /**
     * Every decision is stored as a separate evidence record; repeated consent is
     * legally meaningful and therefore not deduplicated.
     */
    @Transactional
    public ConsentResponse record(UUID userId, ConsentRequest request, String ipAddress, String userAgent) {
        if (!users.existsById(userId)) {
            throw new NotFoundException("User not found");
        }
        LegalDocument document = documents.findByIdAndActiveTrue(request.legalDocumentId())
                .orElseThrow(() -> new NotFoundException("Active legal document not found"));

        UserConsent consent = new UserConsent();
        consent.setUserId(userId);
        consent.setLegalDocumentId(document.getId());
        consent.setConsentType(request.consentType().trim());
        consent.setGranted(request.granted());
        consent.setIpHash(hash(ipAddress));
        consent.setUserAgent(truncate(userAgent, 500));
        consents.save(consent);
        return ConsentResponse.from(consent);
    }

    private String hash(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot hash client address", ex);
        }
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
