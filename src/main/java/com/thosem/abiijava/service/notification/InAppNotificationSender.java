package com.thosem.abiijava.service.notification;

import com.thosem.abiijava.entity.notification.Notification;
import com.thosem.abiijava.enums.NotificationChannel;
import org.springframework.stereotype.Component;

@Component
public class InAppNotificationSender implements NotificationChannelSender {

    @Override
    public boolean supports(NotificationChannel channel) {
        return channel == NotificationChannel.IN_APP;
    }

    @Override
    public void send(Notification notification) {
        // In-app notifications are delivered by storing them in the database.
    }
}
