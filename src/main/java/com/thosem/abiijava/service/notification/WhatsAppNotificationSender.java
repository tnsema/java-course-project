package com.thosem.abiijava.service.notification;

import com.thosem.abiijava.entity.notification.Notification;
import com.thosem.abiijava.enums.NotificationChannel;
import com.thosem.abiijava.exception.NotificationDeliveryException;
import org.springframework.stereotype.Component;

@Component
public class WhatsAppNotificationSender implements NotificationChannelSender {

    @Override
    public boolean supports(NotificationChannel channel) {
        return channel == NotificationChannel.WHATSAPP;
    }

    @Override
    public void send(Notification notification) {
        throw new NotificationDeliveryException("Provider not configured.");
    }
}
