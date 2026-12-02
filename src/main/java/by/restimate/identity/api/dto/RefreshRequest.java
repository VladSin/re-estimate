package by.restimate.identity.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "RefreshRequest", description = "Opaque refresh token")
public record RefreshRequest(
        @Schema(description = "Refresh token obtained from login or refresh", example = "opaque-token")
        @NotBlank String refreshToken) {
}
