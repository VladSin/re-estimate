package by.restimate.identity.application;

import by.restimate.common.api.BadRequestException;
import by.restimate.common.api.EmailDeliveryException;
import by.restimate.common.api.ForbiddenException;
import by.restimate.common.api.NotFoundException;
import by.restimate.common.api.UnauthorizedException;
import by.restimate.common.config.JwtConfig;
import by.restimate.identity.domain.EmailVerificationToken;
import by.restimate.identity.domain.PasswordResetToken;
import by.restimate.identity.domain.RefreshToken;
import by.restimate.identity.domain.User;
import by.restimate.identity.infrastructure.EmailVerificationTokenRepository;
import by.restimate.identity.infrastructure.PasswordResetTokenRepository;
import by.restimate.identity.infrastructure.RefreshTokenRepository;
import by.restimate.identity.infrastructure.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final long VERIFICATION_TOKEN_HOURS = 24;
    private static final long PASSWORD_RESET_TOKEN_MINUTES = 60;

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final EmailVerificationTokenRepository verificationTokens;
    private final PasswordResetTokenRepository passwordResetTokens;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;
    private final EmailSender emailSender;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.security.access-token-minutes:10}")
    private long accessMinutes;
    @Value("${app.security.refresh-token-days:30}")
    private long refreshDays;

    public record TokenPair(String accessToken, String refreshToken, long expiresInSeconds) {
    }

    @Transactional
    public void register(String email, String password, String displayName) {
        String normalized = normalize(email);
        if (users.findByEmailIgnoreCase(normalized).isPresent()) {
            // Do not disclose whether an account with this email already exists.
            return;
        }
        User user = new User();
        user.setEmail(normalized);
        user.setPasswordHash(encoder.encode(password));
        user.setDisplayName(displayName.trim());
        users.save(user);
        issueVerificationToken(user);
    }

    @Transactional
    public void resendVerification(String email) {
        users.findByEmailIgnoreCase(normalize(email))
                .filter(user -> !user.isEmailVerified())
                .ifPresent(user -> {
                    verificationTokens.deleteAllByUserId(user.getId());
                    try {
                        issueVerificationToken(user);
                    } catch (EmailDeliveryException ex) {
                        log.warn("Verification email could not be sent to {}", user.getEmail());
                    }
                });
    }

    @Transactional
    public void verifyEmail(String raw) {
        EmailVerificationToken token = verificationTokens.findByTokenHashAndUsedAtIsNull(hash(raw))
                .orElseThrow(() -> new BadRequestException("Invalid verification token"));
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Verification token expired");
        }
        User user = users.findById(token.getUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        user.setEmailVerified(true);
        token.setUsedAt(Instant.now());
    }

    @Transactional
    public TokenPair login(String email, String password) {
        User user = users.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!encoder.matches(password, user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        requireActiveVerified(user);
        return issue(user, UUID.randomUUID());
    }

    /**
     * Rotation commits before any exception is thrown. Reuse detection must revoke
     * the whole token family durably, so the transaction boundary is managed
     * explicitly instead of rolling back on the resulting 401.
     */
    public TokenPair refresh(String raw) {
        Rotation result = transactionTemplate.execute(status -> rotate(hash(raw)));
        if (result == null) {
            throw new UnauthorizedException("Invalid refresh token");
        }
        if (result.pair() != null) {
            return result.pair();
        }
        if (result.failure() == Failure.FORBIDDEN) {
            throw new ForbiddenException(result.message());
        }
        throw new UnauthorizedException(result.message());
    }

    private Rotation rotate(String tokenHash) {
        Instant now = Instant.now();
        RefreshToken token = refreshTokens.findByTokenHashForUpdate(tokenHash).orElse(null);
        if (token == null) {
            return Rotation.unauthorized("Invalid refresh token");
        }
        if (token.getExpiresAt().isBefore(now)) {
            refreshTokens.revokeIfActive(token.getId(), now);
            return Rotation.unauthorized("Refresh token expired");
        }
        if (token.getRevokedAt() != null) {
            refreshTokens.revokeAllByFamilyId(token.getFamilyId(), now);
            return Rotation.unauthorized("Refresh token has already been used");
        }
        if (refreshTokens.revokeIfActive(token.getId(), now) == 0) {
            refreshTokens.revokeAllByFamilyId(token.getFamilyId(), now);
            return Rotation.unauthorized("Refresh token has already been used");
        }
        User user = users.findById(token.getUserId()).orElse(null);
        if (user == null) {
            return Rotation.unauthorized("Invalid refresh token");
        }
        if (!user.isEmailVerified()) {
            refreshTokens.revokeAllByFamilyId(token.getFamilyId(), now);
            return Rotation.forbidden("Email address is not verified");
        }
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            refreshTokens.revokeAllByFamilyId(token.getFamilyId(), now);
            return Rotation.forbidden("Account is not active");
        }
        return Rotation.ok(issue(user, token.getFamilyId()));
    }

    @Transactional
    public void logout(String raw) {
        refreshTokens.findByTokenHashForUpdate(hash(raw)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                refreshTokens.revokeAllByFamilyId(token.getFamilyId(), Instant.now());
            }
        });
    }

    @Transactional
    public void requestPasswordReset(String email) {
        users.findByEmailIgnoreCase(normalize(email)).ifPresent(user -> {
            passwordResetTokens.deleteAllByUserId(user.getId());
            String raw = randomToken();
            PasswordResetToken token = new PasswordResetToken();
            token.setUserId(user.getId());
            token.setTokenHash(hash(raw));
            token.setExpiresAt(Instant.now().plusSeconds(PASSWORD_RESET_TOKEN_MINUTES * 60));
            passwordResetTokens.save(token);
            try {
                emailSender.sendPasswordReset(user.getEmail(), raw);
            } catch (EmailDeliveryException ex) {
                log.warn("Password reset email could not be sent to {}", user.getEmail());
            }
        });
    }

    @Transactional
    public void resetPassword(String raw, String newPassword) {
        PasswordResetToken token = passwordResetTokens.findByTokenHashAndUsedAtIsNull(hash(raw))
                .orElseThrow(() -> new BadRequestException("Invalid password reset token"));
        if (token.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Password reset token expired");
        }
        User user = users.findById(token.getUserId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ForbiddenException("Account is not active");
        }
        user.setPasswordHash(encoder.encode(newPassword));
        token.setUsedAt(Instant.now());
        refreshTokens.deleteAllByUserId(user.getId());
    }

    private void issueVerificationToken(User user) {
        String raw = randomToken();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUserId(user.getId());
        token.setTokenHash(hash(raw));
        token.setExpiresAt(Instant.now().plusSeconds(VERIFICATION_TOKEN_HOURS * 3600));
        verificationTokens.save(token);
        emailSender.sendVerification(user.getEmail(), raw);
    }

    private TokenPair issue(User user, UUID familyId) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(accessMinutes * 60);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(user.getId().toString())
                .audience(List.of(JwtConfig.AUDIENCE))
                .id(UUID.randomUUID().toString())
                .claim("email", user.getEmail())
                .build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(
                        JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        String rawRefreshToken = randomToken();
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUserId(user.getId());
        refreshToken.setFamilyId(familyId);
        refreshToken.setTokenHash(hash(rawRefreshToken));
        refreshToken.setExpiresAt(now.plusSeconds(refreshDays * 86400));
        refreshTokens.save(refreshToken);
        return new TokenPair(accessToken, rawRefreshToken, accessMinutes * 60);
    }

    private enum Failure {
        UNAUTHORIZED, FORBIDDEN
    }

    private record Rotation(TokenPair pair, Failure failure, String message) {
        static Rotation ok(TokenPair pair) {
            return new Rotation(pair, null, null);
        }

        static Rotation unauthorized(String message) {
            return new Rotation(null, Failure.UNAUTHORIZED, message);
        }

        static Rotation forbidden(String message) {
            return new Rotation(null, Failure.FORBIDDEN, message);
        }
    }

    private void requireActiveVerified(User user) {
        if (!user.isEmailVerified()) {
            throw new ForbiddenException("Email address is not verified");
        }
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ForbiddenException("Account is not active");
        }
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String randomToken() {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
