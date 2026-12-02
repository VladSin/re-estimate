package by.restimate.identity.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "LoginRequest", description = "Email/password login payload")
public record LoginRequest(
        @Schema(description = "User email", example = "user@example.com")
        @Email @NotBlank String email,
        @Schema(description = "User password", example = "correct horse battery staple")
        @NotBlank String password) {
}
