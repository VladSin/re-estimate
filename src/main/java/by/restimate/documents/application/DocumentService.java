package by.restimate.documents.application;

import by.restimate.common.api.BadRequestException;
import by.restimate.documents.api.dto.LegalDocumentResponse;
import by.restimate.documents.infrastructure.LegalDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final LegalDocumentRepository documents;

    @Transactional(readOnly = true)
    public List<LegalDocumentResponse> listActive(String documentType) {
        if (documentType == null || documentType.isBlank()) {
            return documents.findAllByActiveTrueOrderByDocumentTypeAscPublishedAtDesc()
                    .stream()
                    .map(LegalDocumentResponse::from)
                    .toList();
        }
        if (documentType.length() > 40) {
            throw new BadRequestException("documentType is too long");
        }
        return documents.findAllByActiveTrueAndDocumentTypeOrderByPublishedAtDesc(documentType.trim())
                .stream()
                .map(LegalDocumentResponse::from)
                .toList();
    }
}
