package com.thosem.abiijava.service.notification;

import com.thosem.abiijava.entity.notification.Notification;
import com.thosem.abiijava.enums.NotificationChannel;

public interface NotificationChannelSender {

    boolean supports(NotificationChannel channel);

    void send(Notification notification);
}
