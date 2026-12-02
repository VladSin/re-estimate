package by.restimate.identity.api.dto;

import by.restimate.identity.domain.User;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(name = "UserProfileResponse", description = "Current user profile")
public record UserProfileResponse(
        UUID id,
        String email,
        String displayName,
        boolean emailVerified,
        String status,
        Instant createdAt,
        Instant updatedAt) {

    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(user.getId(), user.getEmail(), user.getDisplayName(),
                user.isEmailVerified(), user.getStatus(), user.getCreatedAt(), user.getUpdatedAt());
    }
}
