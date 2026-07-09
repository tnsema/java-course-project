package com.thosem.abiijava.service.notification;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.notification.Notification;
import com.thosem.abiijava.enums.NotificationChannel;
import com.thosem.abiijava.enums.NotificationDeliveryMode;
import com.thosem.abiijava.enums.NotificationPriority;
import com.thosem.abiijava.enums.NotificationStatus;
import com.thosem.abiijava.enums.PreferredCommunicationChannel;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.NotificationDeliveryException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.notification.NotificationRepository;
import com.thosem.abiijava.repository.preference.UserPreferenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final List<NotificationChannelSender> senders;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserPreferenceRepository userPreferenceRepository,
            List<NotificationChannelSender> senders
    ) {
        this.notificationRepository = notificationRepository;
        this.userPreferenceRepository = userPreferenceRepository;
        this.senders = senders;
    }

    @Transactional
    public Notification notifyInApp(User recipient, String title, String message) {
        return createNotification(recipient, NotificationChannel.IN_APP, NotificationDeliveryMode.NOW, title, message, null);
    }

    @Transactional
    public Notification notifyEmailNow(User recipient, String title, String message) {
        return createNotification(recipient, NotificationChannel.EMAIL, NotificationDeliveryMode.NOW, title, message, null);
    }

    @Transactional
    public Notification notifyEmailAsync(User recipient, String title, String message) {
        return createNotification(recipient, NotificationChannel.EMAIL, NotificationDeliveryMode.ASYNC, title, message, null);
    }

    @Transactional
    public Notification notifyEmailScheduled(User recipient, String title, String message, LocalDateTime scheduledAt) {
        return createNotification(recipient, NotificationChannel.EMAIL, NotificationDeliveryMode.SCHEDULED, title, message, scheduledAt);
    }

    @Transactional
    public Notification notifyPreferredNow(User recipient, String title, String message) {
        return createNotification(recipient, resolvePreferredChannel(recipient), NotificationDeliveryMode.NOW, title, message, null);
    }

    @Transactional
    public Notification notifyPreferredAsync(User recipient, String title, String message) {
        return createNotification(recipient, resolvePreferredChannel(recipient), NotificationDeliveryMode.ASYNC, title, message, null);
    }

    @Transactional
    public Notification createNotification(
            User recipient,
            NotificationChannel channel,
            NotificationDeliveryMode deliveryMode,
            String title,
            String message,
            LocalDateTime scheduledAt
    ) {
        validateCreateRequest(recipient, channel, deliveryMode, title, message, scheduledAt);

        NotificationStatus status = channel == NotificationChannel.IN_APP
                ? NotificationStatus.SENT
                : NotificationStatus.PENDING;

        Notification notification = new Notification(
                recipient,
                channel,
                deliveryMode,
                title,
                message,
                resolveTargetAddress(recipient, channel),
                status,
                NotificationPriority.NORMAL,
                deliveryMode == NotificationDeliveryMode.SCHEDULED ? scheduledAt : null
        );

        Notification savedNotification = notificationRepository.save(notification);

        if (channel == NotificationChannel.IN_APP) {
            savedNotification.markSent(LocalDateTime.now());
            return notificationRepository.save(savedNotification);
        }

        if (deliveryMode == NotificationDeliveryMode.NOW) {
            return sendNow(savedNotification);
        }

        return savedNotification;
    }

    @Transactional
    public Notification sendNow(Notification notification) {
        if (notification.getChannel() == NotificationChannel.IN_APP) {
            notification.markSent(LocalDateTime.now());
            return notificationRepository.save(notification);
        }

        notification.markProcessing();
        notificationRepository.save(notification);

        try {
            findSender(notification.getChannel()).send(notification);
            notification.markSent(LocalDateTime.now());
        } catch (RuntimeException ex) {
            notification.markFailed(resolveFailureReason(ex), LocalDateTime.now());
        }

        return notificationRepository.save(notification);
    }

    @Transactional
    public Notification markAsRead(Long notificationId, User user) {
        Notification notification = notificationRepository.findByIdAndRecipient(notificationId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        notification.markRead(LocalDateTime.now());
        return notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(User user) {
        List<Notification> notifications = notificationRepository.findByRecipientAndReadAtIsNullOrderByCreatedAtDesc(user);
        LocalDateTime now = LocalDateTime.now();
        notifications.forEach(notification -> notification.markRead(now));
        notificationRepository.saveAll(notifications);
    }

    @Transactional(readOnly = true)
    public List<Notification> findForUser(User user) {
        return notificationRepository.findByRecipientOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public List<Notification> findUnreadForUser(User user) {
        return notificationRepository.findByRecipientAndReadAtIsNullOrderByCreatedAtDesc(user);
    }

    @Transactional(readOnly = true)
    public long countUnreadForUser(User user) {
        return notificationRepository.countByRecipientAndReadAtIsNull(user);
    }

    private void validateCreateRequest(
            User recipient,
            NotificationChannel channel,
            NotificationDeliveryMode deliveryMode,
            String title,
            String message,
            LocalDateTime scheduledAt
    ) {
        if (recipient == null) {
            throw new BadRequestException("Notification recipient is required.");
        }
        if (!StringUtils.hasText(title)) {
            throw new BadRequestException("Notification title is required.");
        }
        if (!StringUtils.hasText(message)) {
            throw new BadRequestException("Notification message is required.");
        }
        if (channel == NotificationChannel.IN_APP && deliveryMode != NotificationDeliveryMode.NOW) {
            throw new BadRequestException("In-app notifications are stored immediately.");
        }
        if (deliveryMode == NotificationDeliveryMode.SCHEDULED && scheduledAt == null) {
            throw new BadRequestException("Scheduled notifications require scheduledAt.");
        }
        if (deliveryMode != NotificationDeliveryMode.SCHEDULED && scheduledAt != null) {
            throw new BadRequestException("scheduledAt is only valid for scheduled notifications.");
        }
    }

    private String resolveTargetAddress(User recipient, NotificationChannel channel) {
        return switch (channel) {
            case IN_APP -> null;
            case EMAIL -> recipient.getEmail();
            case SMS, WHATSAPP -> recipient.getPhone();
        };
    }

    private NotificationChannel resolvePreferredChannel(User recipient) {
        PreferredCommunicationChannel preferredChannel = userPreferenceRepository.findByUser(recipient)
                .map(preference -> preference.getCommunicationChannel())
                .orElse(PreferredCommunicationChannel.EMAIL);

        NotificationChannel channel = switch (preferredChannel) {
            case EMAIL -> NotificationChannel.EMAIL;
            case SMS -> NotificationChannel.SMS;
            case WHATSAPP -> NotificationChannel.WHATSAPP;
        };

        if ((channel == NotificationChannel.SMS || channel == NotificationChannel.WHATSAPP)
                && !StringUtils.hasText(recipient.getPhone())) {
            return NotificationChannel.EMAIL;
        }

        return channel;
    }

    private NotificationChannelSender findSender(NotificationChannel channel) {
        return senders.stream()
                .filter(sender -> sender.supports(channel))
                .findFirst()
                .orElseThrow(() -> new NotificationDeliveryException("No sender configured for " + channel + "."));
    }

    private String resolveFailureReason(RuntimeException ex) {
        return StringUtils.hasText(ex.getMessage()) ? ex.getMessage() : ex.getClass().getSimpleName();
    }
}
