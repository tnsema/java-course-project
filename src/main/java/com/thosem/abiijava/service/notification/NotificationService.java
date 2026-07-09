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
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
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
    public Notification sendSecurityCode(
            User recipient,
            NotificationChannel channel,
            String title,
            String introduction,
            String code,
            int ttlMinutes
    ) {
        String storedMessage = "A security code was issued to your verified contact address.";
        Notification notification = new Notification(
                recipient,
                channel,
                NotificationDeliveryMode.NOW,
                title,
                storedMessage,
                resolveTargetAddress(recipient, channel),
                NotificationStatus.PENDING,
                NotificationPriority.HIGH,
                null
        );
        notification.setDeliveryMessage(
                introduction + "\n\n" + code + "\n\nThis code expires in " + ttlMinutes + " minutes."
        );
        return sendNow(notificationRepository.save(notification));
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
            String reason = resolveFailureReason(ex);
            notification.markFailed(reason, LocalDateTime.now());
            log.warn("Notification delivery failed. channel={}, notificationId={}, reason={}",
                    notification.getChannel(), notification.getPublicId(), reason);
        }

        return notificationRepository.save(notification);
    }

    @Transactional
    public Notification markAsRead(UUID notificationId, User user) {
        Notification notification = notificationRepository.findByPublicIdAndRecipientAndChannel(
                        notificationId, user, NotificationChannel.IN_APP)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));
        notification.markRead(LocalDateTime.now());
        return notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(User user) {
        List<Notification> notifications =
                notificationRepository.findByRecipientAndChannelAndReadAtIsNullOrderByCreatedAtDesc(
                        user, NotificationChannel.IN_APP);
        LocalDateTime now = LocalDateTime.now();
        notifications.forEach(notification -> notification.markRead(now));
        notificationRepository.saveAll(notifications);
    }

    @Transactional(readOnly = true)
    public List<Notification> findForUser(User user) {
        return notificationRepository.findByRecipientAndChannelOrderByCreatedAtDesc(
                user, NotificationChannel.IN_APP, PageRequest.of(0, 100));
    }

    @Transactional(readOnly = true)
    public List<Notification> findUnreadForUser(User user) {
        return notificationRepository.findByRecipientAndChannelAndReadAtIsNullOrderByCreatedAtDesc(
                user, NotificationChannel.IN_APP);
    }

    @Transactional(readOnly = true)
    public long countUnreadForUser(User user) {
        return notificationRepository.countByRecipientAndChannelAndReadAtIsNull(
                user, NotificationChannel.IN_APP);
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
