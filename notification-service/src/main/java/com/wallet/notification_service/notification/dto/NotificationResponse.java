package com.wallet.notification_service.notification.dto;

import com.wallet.notification_service.notification.Notification;
import com.wallet.notification_service.notification.NotificationType;

import java.time.Instant;

public record NotificationResponse(
        Long id, NotificationType type, String title, String message,
        String referenceId, boolean read, Instant createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(),
                n.getReferenceId(), n.isRead(), n.getCreatedAt());
    }
}