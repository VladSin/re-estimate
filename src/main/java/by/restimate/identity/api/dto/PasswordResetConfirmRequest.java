package by.restimate.identity.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "PasswordResetConfirmRequest", description = "Finish the password reset flow")
public record PasswordResetConfirmRequest(
        @Schema(description = "Password reset token from the email")
        @NotBlank String token,
        @Schema(description = "New password, 12 to 128 characters", example = "correct horse battery staple")
        @NotBlank @Size(min = 12, max = 128) String newPassword) {
}
