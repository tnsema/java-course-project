package com.thosem.abiijava.service.notification;

import com.thosem.abiijava.entity.notification.Notification;
import com.thosem.abiijava.enums.NotificationChannel;
import com.thosem.abiijava.exception.NotificationDeliveryException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
public class EmailNotificationSender implements NotificationChannelSender {

    private final JavaMailSender javaMailSender;
    private final TemplateEngine templateEngine;
    private final String fromAddress;

    public EmailNotificationSender(
            JavaMailSender javaMailSender,
            TemplateEngine templateEngine,
            @Value("${app.mail.from:no-reply@abii.local}") String fromAddress
    ) {
        this.javaMailSender = javaMailSender;
        this.templateEngine = templateEngine;
        this.fromAddress = fromAddress;
    }

    @Override
    public boolean supports(NotificationChannel channel) {
        return channel == NotificationChannel.EMAIL;
    }

    @Override
    public void send(Notification notification) {
        if (notification.getTargetAddress() == null || notification.getTargetAddress().isBlank()) {
            throw new NotificationDeliveryException("Email target address is missing.");
        }

        Context context = new Context(Locale.getDefault());
        context.setVariable("title", notification.getTitle());
        context.setVariable("message", notification.getDeliveryMessage());
        context.setVariable("recipientAddress", notification.getTargetAddress());
        context.setVariable("appName", "ABII");
        context.setVariable("emailHeaderUrl", "cid:emailHeader");

        String html = templateEngine.process("email/notification", context);

        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                    mimeMessage,
                    MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                    StandardCharsets.UTF_8.name()
            );
            helper.setFrom(fromAddress);
            helper.setTo(notification.getTargetAddress());
            helper.setSubject(notification.getTitle());
            helper.setText(notification.getDeliveryMessage(), html);
            helper.addInline("emailHeader", new ClassPathResource("static/images/email-header.png"), "image/png");
            javaMailSender.send(mimeMessage);
        } catch (MessagingException | MailException ex) {
            throw new NotificationDeliveryException("Email delivery failed: " + ex.getMessage(), ex);
        }
    }
}
