package by.restimate.identity.application;

import by.restimate.identity.domain.*;
import by.restimate.identity.infrastructure.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final EmailVerificationTokenRepository verificationTokens;
    private final PasswordEncoder encoder;
    private final JwtEncoder jwtEncoder;
    private final EmailSender emailSender;
    @Value("${app.security.access-token-minutes:10}")
    private long accessMinutes;
    @Value("${app.security.refresh-token-days:30}")
    private long refreshDays;

    public record TokenPair(String accessToken, String refreshToken, long expiresInSeconds) {
    }

    @Transactional
    public void register(String email, String password, String displayName) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (users.findByEmailIgnoreCase(normalized).isPresent())
            throw new IllegalStateException("Email is already registered");
        User u = new User();
        u.setEmail(normalized);
        u.setPasswordHash(encoder.encode(password));
        u.setDisplayName(displayName.trim());
        users.save(u);
        String raw = randomToken();
        EmailVerificationToken t = new EmailVerificationToken();
        t.setUserId(u.getId());
        t.setTokenHash(hash(raw));
        t.setExpiresAt(Instant.now().plus(24, java.time.temporal.ChronoUnit.HOURS));
        verificationTokens.save(t);
        emailSender.sendVerification(normalized, raw);
    }

    @Transactional
    public void verifyEmail(String raw) {
        EmailVerificationToken t = verificationTokens.findByTokenHashAndUsedAtIsNull(hash(raw)).orElseThrow(() -> new IllegalArgumentException("Invalid verification token"));
        if (t.getExpiresAt().isBefore(Instant.now())) throw new IllegalArgumentException("Verification token expired");
        User u = users.findById(t.getUserId()).orElseThrow();
        u.setEmailVerified(true);
        t.setUsedAt(Instant.now());
    }

    @Transactional
    public TokenPair login(String email, String password) {
        User u = users.findByEmailIgnoreCase(email.trim()).orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!encoder.matches(password, u.getPasswordHash()))
            throw new IllegalArgumentException("Invalid email or password");
        if (!u.isEmailVerified()) throw new IllegalStateException("Email address is not verified");
        return issue(u);
    }

    @Transactional
    public TokenPair refresh(String raw) {
        RefreshToken old = refreshTokens.findByTokenHashAndRevokedAtIsNull(hash(raw)).orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));
        if (old.getExpiresAt().isBefore(Instant.now())) {
            old.setRevokedAt(Instant.now());
            throw new IllegalArgumentException("Refresh token expired");
        }
        old.setRevokedAt(Instant.now());
        User u = users.findById(old.getUserId()).orElseThrow();
        return issue(u);
    }

    @Transactional
    public void logout(String raw) {
        refreshTokens.findByTokenHashAndRevokedAtIsNull(hash(raw)).ifPresent(t -> t.setRevokedAt(Instant.now()));
    }

    private TokenPair issue(User u) {
        Instant now = Instant.now(), exp = now.plusSeconds(accessMinutes * 60);
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("r-estimate").issuedAt(now).expiresAt(exp).subject(u.getId().toString()).claim("email", u.getEmail()).build();
        String access = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build(), claims)).getTokenValue();
        String raw = randomToken();
        RefreshToken rt = new RefreshToken();
        rt.setUserId(u.getId());
        rt.setTokenHash(hash(raw));
        rt.setExpiresAt(now.plusSeconds(refreshDays * 86400));
        refreshTokens.save(rt);
        return new TokenPair(access, raw, accessMinutes * 60);
    }

    private static String randomToken() {
        byte[] b = new byte[48];
        new java.security.SecureRandom().nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
