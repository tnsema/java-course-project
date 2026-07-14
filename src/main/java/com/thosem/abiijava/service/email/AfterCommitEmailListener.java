package com.thosem.abiijava.service.email;

import com.thosem.abiijava.service.security.SecurityAuditService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class AfterCommitEmailListener {
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;
    private final SecurityAuditService auditService;
    private final String from;

    public AfterCommitEmailListener(
            JavaMailSender mailSender,
            TemplateEngine templateEngine,
            SecurityAuditService auditService,
            @Value("${app.mail.from}") String from
    ) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.auditService = auditService;
        this.from = from;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void deliver(AfterCommitEmailEvent event) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(event.to());
            helper.setSubject(event.subject());
            helper.setText(event.body(), renderHtml(event));
            helper.addInline("emailHeader", new ClassPathResource("static/images/email-header.png"), "image/png");
            mailSender.send(message);
        } catch (MessagingException | MailException ex) {
            auditService.failure("EMAIL_DELIVERY", null,
                    "type=after_commit;recipient=" + redact(event.to()));
        }
    }

    private String renderHtml(AfterCommitEmailEvent event) {
        Context context = new Context(Locale.getDefault());
        context.setVariable("title", event.subject());
        context.setVariable("message", event.body());
        context.setVariable("recipientAddress", event.to());
        context.setVariable("appName", "ABII");
        context.setVariable("emailHeaderUrl", "cid:emailHeader");
        return templateEngine.process("email/notification", context);
    }

    private String redact(String address) {
        int at = address == null ? -1 : address.indexOf('@');
        return at <= 1 ? "redacted" : address.charAt(0) + "***" + address.substring(at);
    }
}
