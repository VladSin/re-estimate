package by.restimate.identity.application;

import by.restimate.common.api.BadRequestException;
import by.restimate.common.api.ForbiddenException;
import by.restimate.common.api.UnauthorizedException;
import by.restimate.identity.domain.EmailVerificationToken;
import by.restimate.identity.domain.PasswordResetToken;
import by.restimate.identity.domain.RefreshToken;
import by.restimate.identity.domain.User;
import by.restimate.identity.infrastructure.EmailVerificationTokenRepository;
import by.restimate.identity.infrastructure.PasswordResetTokenRepository;
import by.restimate.identity.infrastructure.RefreshTokenRepository;
import by.restimate.identity.infrastructure.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository users;
    @Mock
    private RefreshTokenRepository refreshTokens;
    @Mock
    private EmailVerificationTokenRepository verificationTokens;
    @Mock
    private PasswordResetTokenRepository passwordResetTokens;
    @Mock
    private PasswordEncoder encoder;
    @Mock
    private JwtEncoder jwtEncoder;
    @Mock
    private EmailSender emailSender;
    @Mock
    private TransactionTemplate transactionTemplate;

    @InjectMocks
    private AuthService service;

    private UUID userId;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "accessMinutes", 10L);
        ReflectionTestUtils.setField(service, "refreshDays", 30L);
        userId = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("access-token").header("alg", "HS256")
                .subject(userId.toString()).build();
        lenient().when(jwtEncoder.encode(any())).thenReturn(jwt);
        lenient().when(transactionTemplate.execute(any())).thenAnswer(invocation -> {
            TransactionCallback<?> callback = invocation.getArgument(0);
            return callback.doInTransaction(null);
        });
        lenient().when(users.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            if (user.getId() == null) {
                user.setId(UUID.randomUUID());
            }
            return user;
        });
    }

    @Test
    void registerCreatesUnverifiedUserAndSendsVerification() {
        when(users.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.empty());
        when(encoder.encode("secret-password")).thenReturn("hash");

        service.register(" USER@example.com ", "secret-password", " Ivan ");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(users).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("user@example.com");
        assertThat(userCaptor.getValue().getDisplayName()).isEqualTo("Ivan");
        assertThat(userCaptor.getValue().isEmailVerified()).isFalse();
        verify(verificationTokens).save(any(EmailVerificationToken.class));
        verify(emailSender).sendVerification(eq("user@example.com"), anyString());
    }

    @Test
    void registerDoesNotDiscloseDuplicateEmail() {
        when(users.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(new User()));

        service.register("user@example.com", "secret-password", "Ivan");

        verify(users, never()).save(any());
        verify(emailSender, never()).sendVerification(anyString(), anyString());
    }

    @Test
    void loginRejectsUnknownEmailWithGenericMessage() {
        when(users.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login("user@example.com", "password"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid email or password");
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = verifiedUser();
        when(users.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(encoder.matches("password", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login("user@example.com", "password"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void loginRejectsUnverifiedEmail() {
        User user = verifiedUser();
        user.setEmailVerified(false);
        when(users.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(encoder.matches("password", "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.login("user@example.com", "password"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Email address is not verified");
    }

    @Test
    void loginRejectsInactiveAccount() {
        User user = verifiedUser();
        user.setStatus("BLOCKED");
        when(users.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(encoder.matches("password", "hash")).thenReturn(true);

        assertThatThrownBy(() -> service.login("user@example.com", "password"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("Account is not active");
    }

    @Test
    void loginIssuesTokenPair() {
        User user = verifiedUser();
        when(users.findByEmailIgnoreCase("user@example.com")).thenReturn(Optional.of(user));
        when(encoder.matches("password", "hash")).thenReturn(true);

        AuthService.TokenPair pair = service.login("user@example.com", "password");

        assertThat(pair.accessToken()).isEqualTo("access-token");
        assertThat(pair.refreshToken()).isNotBlank();
        assertThat(pair.expiresInSeconds()).isEqualTo(600);
        verify(refreshTokens).save(any(RefreshToken.class));
    }

    @Test
    void refreshRotatesActiveTokenAndKeepsFamily() {
        RefreshToken token = activeRefreshToken();
        when(refreshTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(token));
        when(refreshTokens.revokeIfActive(eq(token.getId()), any(Instant.class))).thenReturn(1);
        when(users.findById(userId)).thenReturn(Optional.of(verifiedUser()));

        AuthService.TokenPair pair = service.refresh("raw-token");

        assertThat(pair.accessToken()).isEqualTo("access-token");
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokens).save(captor.capture());
        assertThat(captor.getValue().getFamilyId()).isEqualTo(token.getFamilyId());
    }

    @Test
    void refreshReuseRevokesWholeFamily() {
        RefreshToken token = activeRefreshToken();
        token.setRevokedAt(Instant.now());
        when(refreshTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.refresh("raw-token"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Refresh token has already been used");
        verify(refreshTokens).revokeAllByFamilyId(eq(token.getFamilyId()), any(Instant.class));
    }

    @Test
    void refreshExpiredRevokesToken() {
        RefreshToken token = activeRefreshToken();
        token.setExpiresAt(Instant.now().minusSeconds(1));
        when(refreshTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.refresh("raw-token"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Refresh token expired");
        verify(refreshTokens).revokeIfActive(eq(token.getId()), any(Instant.class));
    }

    @Test
    void logoutRevokesFamily() {
        RefreshToken token = activeRefreshToken();
        when(refreshTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(token));

        service.logout("raw-token");

        verify(refreshTokens).revokeAllByFamilyId(eq(token.getFamilyId()), any(Instant.class));
    }

    @Test
    void verifyEmailRejectsExpiredToken() {
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUserId(userId);
        token.setExpiresAt(Instant.now().minusSeconds(1));
        when(verificationTokens.findByTokenHashAndUsedAtIsNull(anyString())).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.verifyEmail("raw-token"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Verification token expired");
    }

    @Test
    void verifyEmailMarksUserAndToken() {
        EmailVerificationToken token = new EmailVerificationToken();
        token.setUserId(userId);
        token.setExpiresAt(Instant.now().plusSeconds(60));
        User user = verifiedUser();
        user.setEmailVerified(false);
        when(verificationTokens.findByTokenHashAndUsedAtIsNull(anyString())).thenReturn(Optional.of(token));
        when(users.findById(userId)).thenReturn(Optional.of(user));

        service.verifyEmail("raw-token");

        assertThat(user.isEmailVerified()).isTrue();
        assertThat(token.getUsedAt()).isNotNull();
    }

    @Test
    void resetPasswordRejectsExpiredToken() {
        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(userId);
        token.setExpiresAt(Instant.now().minusSeconds(1));
        when(passwordResetTokens.findByTokenHashAndUsedAtIsNull(anyString())).thenReturn(Optional.of(token));

        assertThatThrownBy(() -> service.resetPassword("raw-token", "new-password"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Password reset token expired");
    }

    @Test
    void resetPasswordRevokesRefreshTokens() {
        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(userId);
        token.setExpiresAt(Instant.now().plusSeconds(60));
        User user = verifiedUser();
        when(passwordResetTokens.findByTokenHashAndUsedAtIsNull(anyString())).thenReturn(Optional.of(token));
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(encoder.encode("new-password")).thenReturn("new-hash");

        service.resetPassword("raw-token", "new-password");

        assertThat(user.getPasswordHash()).isEqualTo("new-hash");
        assertThat(token.getUsedAt()).isNotNull();
        verify(refreshTokens).deleteAllByUserId(userId);
    }

    private User verifiedUser() {
        User user = new User();
        user.setId(userId);
        user.setEmail("user@example.com");
        user.setPasswordHash("hash");
        user.setDisplayName("User");
        user.setEmailVerified(true);
        user.setStatus("ACTIVE");
        return user;
    }

    private RefreshToken activeRefreshToken() {
        RefreshToken token = new RefreshToken();
        token.setId(UUID.randomUUID());
        token.setUserId(userId);
        token.setFamilyId(UUID.randomUUID());
        token.setExpiresAt(Instant.now().plusSeconds(3600));
        return token;
    }
}
