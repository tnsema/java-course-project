package com.thosem.abiijava.service.instructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.thosem.abiijava.service.email.AfterCommitEmailPublisher;

import java.nio.charset.StandardCharsets;

@Service
public class InstructorApplicantEmailService {
    private final AfterCommitEmailPublisher emailPublisher;
    private final String baseUrl;

    public InstructorApplicantEmailService(
            AfterCommitEmailPublisher emailPublisher,
            @Value("${app.base-url:http://localhost:8080}") String baseUrl
    ) {
        this.emailPublisher = emailPublisher;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    public void acknowledge(String email, String firstName, java.util.UUID publicId, String rawToken) {
        String link = applicationLink(publicId, rawToken);
        send(email, "ABII instructor application received",
                "Hello " + firstName + ",\n\nWe received your instructor application. " +
                "Our team will review it and contact you by email.\n\nKeep this private link in case " +
                "we request updates:\n\n" + link);
    }

    public void sendAccountSetup(String email, String firstName, String rawToken) {
        String link = baseUrl + "/account-setup?token=" +
                java.net.URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
        send(email, "Set up your ABII instructor account",
                "Hello " + firstName + ",\n\nYour instructor application was approved. " +
                "Set your password using this single-use link within 24 hours:\n\n" + link);
    }

    public void reject(String email, String firstName, String notes) {
        send(email, "ABII instructor application update",
                "Hello " + firstName + ",\n\nWe are unable to approve your application at this time.\n\n" + notes);
    }

    public void requestMoreInformation(String email, String firstName, String notes,
                                       java.util.UUID publicId, String rawToken) {
        send(email, "More information required for your ABII application",
                "Hello " + firstName + ",\n\nWe need more information before continuing our review:\n\n" +
                notes + "\n\nUpdate and resubmit securely here:\n\n" + applicationLink(publicId, rawToken));
    }

    private String applicationLink(java.util.UUID publicId, String rawToken) {
        return baseUrl + "/become-instructor/" + publicId + "/edit?token=" +
                java.net.URLEncoder.encode(rawToken, StandardCharsets.UTF_8);
    }

    private void send(String to, String subject, String body) {
        emailPublisher.publish(to, subject, body);
    }
}
