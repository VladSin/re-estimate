package by.restimate.identity.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "TokenResponse", description = "Issued access and refresh tokens")
public record TokenResponse(
        @Schema(description = "Signed JWT access token")
        String accessToken,
        @Schema(description = "Opaque refresh token; store securely")
        String refreshToken,
        @Schema(description = "Always Bearer", example = "Bearer")
        String tokenType,
        @Schema(description = "Access token lifetime in seconds", example = "600")
        long expiresInSeconds) {
}
