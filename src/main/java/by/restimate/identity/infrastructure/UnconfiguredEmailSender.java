package by.restimate.identity.infrastructure;

import by.restimate.common.api.EmailDeliveryException;
import by.restimate.identity.application.EmailSender;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!local & !test")
public class UnconfiguredEmailSender implements EmailSender {
    public void sendVerification(String email, String rawToken) {
        throw new EmailDeliveryException("A production EmailSender must be configured before registration is enabled");
    }

    public void sendPasswordReset(String email, String rawToken) {
        throw new EmailDeliveryException("A production EmailSender must be configured before password reset is enabled");
    }
}
