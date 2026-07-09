package com.thosem.abiijava.repository.notification;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.notification.Notification;
import com.thosem.abiijava.enums.NotificationDeliveryMode;
import com.thosem.abiijava.enums.NotificationChannel;
import com.thosem.abiijava.enums.NotificationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientAndChannelOrderByCreatedAtDesc(User recipient, NotificationChannel channel, Pageable pageable);

    List<Notification> findByRecipientAndChannelAndReadAtIsNullOrderByCreatedAtDesc(
            User recipient, NotificationChannel channel
    );

    long countByRecipientAndChannelAndReadAtIsNull(User recipient, NotificationChannel channel);

    long countByStatus(NotificationStatus status);

    Optional<Notification> findByPublicIdAndRecipientAndChannel(
            java.util.UUID publicId, User recipient, NotificationChannel channel
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select n from Notification n
            where n.status = :status
              and n.retryCount < n.maxRetries
              and (
                    n.deliveryMode = :asyncMode
                    or (n.deliveryMode = :scheduledMode and n.scheduledAt <= :now)
                  )
            order by n.priority desc, n.createdAt asc
            """)
    List<Notification> findReadyForDelivery(
            @Param("status") NotificationStatus status,
            @Param("asyncMode") NotificationDeliveryMode asyncMode,
            @Param("scheduledMode") NotificationDeliveryMode scheduledMode,
            @Param("now") LocalDateTime now,
            Pageable pageable
    );
}
