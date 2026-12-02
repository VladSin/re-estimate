package by.restimate.identity.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "ResendVerificationRequest", description = "Request a new email verification message")
public record ResendVerificationRequest(
        @Schema(description = "Account email", example = "user@example.com")
        @Email @NotBlank String email) {
}
