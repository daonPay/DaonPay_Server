package com.daon.daonpay.domain.notification.dto.response;

import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import com.daon.daonpay.domain.notification.entity.NotificationType;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;

public record DisasterNotificationResponse(
        Long notificationId,
        NotificationType type,
        String title,
        String content,
        String link,
        @JsonProperty("isRead") boolean isRead,
        Instant createdAt
) {
    public static DisasterNotificationResponse from(DisasterNotification notification) {
        return new DisasterNotificationResponse(
                notification.getId(),
                notification.getType() == null ? NotificationType.DISASTER_ALERT : notification.getType(),
                notification.getTitle(), notification.getContent(), notification.getLink(),
                notification.isRead(), notification.getCreatedAt());
    }
}
