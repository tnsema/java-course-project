package com.thosem.abiijava.service.admin;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.thosem.abiijava.service.email.AfterCommitEmailPublisher;

@Service
public class AdminWelcomeEmailService {
    private final AfterCommitEmailPublisher emailPublisher;
    private final String baseUrl;

    public AdminWelcomeEmailService(
            AfterCommitEmailPublisher emailPublisher,
            @Value("${app.base-url:http://localhost:8080}") String baseUrl
    ) {
        this.emailPublisher = emailPublisher;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public void sendWelcome(String email, String firstName, String temporaryPassword) {
        String body = "Hello " + firstName + ",\n\n" +
                "A ROOT user created an ABII administrator account for you.\n\n" +
                "Sign in: " + baseUrl + "/login\n" +
                "Email: " + email + "\n" +
                "Temporary password: " + temporaryPassword + "\n\n" +
                "You must replace this password immediately after signing in. " +
                "Do not share or reuse the temporary password.";
        emailPublisher.publish(email, "Your ABII administrator account", body);
    }
}
