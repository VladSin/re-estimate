package by.restimate.documents.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

@Schema(name = "ConsentRequest", description = "Evidence of a user consent decision")
public record ConsentRequest(
        @Schema(description = "Active legal document identifier", example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
        @NotNull UUID legalDocumentId,
        @Schema(description = "Consent purpose", example = "PERSONAL_DATA_PROCESSING")
        @NotBlank @Size(max = 40) String consentType,
        @Schema(description = "True when consent is granted, false when withdrawn or refused", example = "true")
        @NotNull Boolean granted) {
}
