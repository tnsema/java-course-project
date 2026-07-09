package com.thosem.abiijava.service.email;

import com.thosem.abiijava.service.security.SecurityAuditService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.nio.charset.StandardCharsets;

@Component
public class AfterCommitEmailListener {
    private final JavaMailSender mailSender;
    private final SecurityAuditService auditService;
    private final String from;

    public AfterCommitEmailListener(
            JavaMailSender mailSender,
            SecurityAuditService auditService,
            @Value("${app.mail.from}") String from
    ) {
        this.mailSender = mailSender;
        this.auditService = auditService;
        this.from = from;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void deliver(AfterCommitEmailEvent event) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(event.to());
            helper.setSubject(event.subject());
            helper.setText(event.body(), false);
            mailSender.send(message);
        } catch (MessagingException | MailException ex) {
            auditService.failure("EMAIL_DELIVERY", null,
                    "type=after_commit;recipient=" + redact(event.to()));
        }
    }

    private String redact(String address) {
        int at = address == null ? -1 : address.indexOf('@');
        return at <= 1 ? "redacted" : address.charAt(0) + "***" + address.substring(at);
    }
}
