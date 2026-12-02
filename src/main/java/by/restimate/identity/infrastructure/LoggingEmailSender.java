package by.restimate.identity.infrastructure;

import by.restimate.identity.application.EmailSender;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile({"local", "test"})
public class LoggingEmailSender implements EmailSender {
    public void sendVerification(String email, String token) {
        log.warn("DEV ONLY verification token for {}: {}", email, token);
    }

    public void sendPasswordReset(String email, String token) {
        log.warn("DEV ONLY password reset token for {}: {}", email, token);
    }
}
