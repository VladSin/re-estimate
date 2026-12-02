package by.restimate.identity.infrastructure;

import by.restimate.identity.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHashAndRevokedAtIsNull(String hash);

    void deleteAllByUserId(UUID userId);
}
