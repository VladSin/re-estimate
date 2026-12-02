package by.restimate.identity.infrastructure;

import by.restimate.identity.application.EmailSender;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local & !test")
public class UnconfiguredEmailSender implements EmailSender {
    public void sendVerification(String email, String rawToken) {
        throw new IllegalStateException("A production EmailSender must be configured before registration is enabled");
    }
}
