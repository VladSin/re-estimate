package by.restimate.identity.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "PasswordResetRequest", description = "Start the password reset flow")
public record PasswordResetRequest(
        @Schema(description = "Account email", example = "user@example.com")
        @Email @NotBlank String email) {
}
