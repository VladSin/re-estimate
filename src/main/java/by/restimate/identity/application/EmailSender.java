package by.restimate.identity.application;

public interface EmailSender {
    void sendVerification(String email, String rawToken);
}
