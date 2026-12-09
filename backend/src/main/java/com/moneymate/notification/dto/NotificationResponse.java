package com.moneymate.notification.dto;

import com.moneymate.notification.entity.Notification;
import java.time.Instant;

public record NotificationResponse(Long id, String title, String message, String type, Long refId, boolean isRead, Instant createdAt) {

    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getTitle(), n.getMessage(), n.getType(), n.getRefId(), n.isRead(), n.getCreatedAt());
    }
}
