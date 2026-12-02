package by.restimate.identity.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "RegisterRequest", description = "Registration payload")
public record RegisterRequest(
        @Schema(description = "User email", example = "user@example.com")
        @Email @NotBlank String email,
        @Schema(description = "Password, 12 to 128 characters", example = "correct horse battery staple")
        @NotBlank @Size(min = 12, max = 128) String password,
        @Schema(description = "Display name", example = "Ivan")
        @NotBlank @Size(max = 160) String displayName) {
}
