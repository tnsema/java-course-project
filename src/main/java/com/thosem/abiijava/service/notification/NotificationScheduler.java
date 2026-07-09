package com.thosem.abiijava.service.notification;

import com.thosem.abiijava.entity.notification.Notification;
import com.thosem.abiijava.enums.NotificationDeliveryMode;
import com.thosem.abiijava.enums.NotificationStatus;
import com.thosem.abiijava.exception.NotificationDeliveryException;
import com.thosem.abiijava.repository.notification.NotificationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class NotificationScheduler {

    private static final int BATCH_SIZE = 50;

    private final NotificationRepository notificationRepository;
    private final List<NotificationChannelSender> senders;

    public NotificationScheduler(
            NotificationRepository notificationRepository,
            List<NotificationChannelSender> senders
    ) {
        this.notificationRepository = notificationRepository;
        this.senders = senders;
    }

    @Scheduled(fixedDelayString = "${app.notifications.worker-delay-ms:60000}")
    @Transactional
    public void processPendingNotifications() {
        List<Notification> notifications = notificationRepository.findReadyForDelivery(
                NotificationStatus.PENDING,
                NotificationDeliveryMode.ASYNC,
                NotificationDeliveryMode.SCHEDULED,
                LocalDateTime.now(),
                PageRequest.of(0, BATCH_SIZE)
        );

        for (Notification notification : notifications) {
            process(notification);
        }
    }

    private void process(Notification notification) {
        notification.markProcessing();
        notificationRepository.save(notification);

        try {
            findSender(notification).send(notification);
            notification.markSent(LocalDateTime.now());
        } catch (RuntimeException ex) {
            String reason = resolveFailureReason(ex);
            if (notification.getRetryCount() + 1 >= notification.getMaxRetries()) {
                notification.markFailed(reason, LocalDateTime.now());
            } else {
                notification.markPendingAfterFailure(reason);
            }
        }

        notificationRepository.save(notification);
    }

    private NotificationChannelSender findSender(Notification notification) {
        return senders.stream()
                .filter(sender -> sender.supports(notification.getChannel()))
                .findFirst()
                .orElseThrow(() -> new NotificationDeliveryException("No sender configured for " + notification.getChannel() + "."));
    }

    private String resolveFailureReason(RuntimeException ex) {
        return StringUtils.hasText(ex.getMessage()) ? ex.getMessage() : ex.getClass().getSimpleName();
    }
}
