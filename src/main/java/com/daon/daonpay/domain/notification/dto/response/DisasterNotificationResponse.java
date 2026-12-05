package com.daon.daonpay.domain.notification.dto.response;

import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import com.daon.daonpay.domain.notification.entity.RiskLevel;
import java.time.Instant;

public record DisasterNotificationResponse(
        Long id,
        RiskLevel riskLevel,
        String region,
        String district,
        String title,
        String message,
        boolean read,
        Instant createdAt
) {
    public static DisasterNotificationResponse from(DisasterNotification notification) {
        return new DisasterNotificationResponse(
                notification.getId(), notification.getRiskLevel(), notification.getRegion(), notification.getDistrict(),
                notification.getTitle(), notification.getMessage(), notification.isRead(), notification.getCreatedAt());
    }
}
