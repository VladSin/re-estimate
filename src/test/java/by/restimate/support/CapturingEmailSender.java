package by.restimate.support;

import by.restimate.identity.application.EmailSender;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Test-only sender that captures raw tokens so integration tests can exercise
 * the real verification and password-reset flows.
 */
public class CapturingEmailSender implements EmailSender {

    private final Map<String, String> verificationTokens = new ConcurrentHashMap<>();
    private final Map<String, String> passwordResetTokens = new ConcurrentHashMap<>();

    @Override
    public void sendVerification(String email, String rawToken) {
        verificationTokens.put(email, rawToken);
    }

    @Override
    public void sendPasswordReset(String email, String rawToken) {
        passwordResetTokens.put(email, rawToken);
    }

    public String verificationToken(String email) {
        return verificationTokens.get(email);
    }

    public String passwordResetToken(String email) {
        return passwordResetTokens.get(email);
    }

    public void clear() {
        verificationTokens.clear();
        passwordResetTokens.clear();
    }
}
