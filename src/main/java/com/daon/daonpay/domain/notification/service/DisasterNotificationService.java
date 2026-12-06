package com.daon.daonpay.domain.notification.service;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.notification.dto.response.DisasterNotificationResponse;
import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import com.daon.daonpay.domain.notification.entity.RiskLevel;
import com.daon.daonpay.domain.notification.repository.DisasterNotificationRepository;
import com.daon.daonpay.domain.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DisasterNotificationService {

    private final UserRepository userRepository;
    private final DisasterNotificationRepository notificationRepository;

    /** 모델이 위험 안내를 권고한 경우에만 분석 지역의 모든 사용자에게 DB 알림을 만든다. */
    @Transactional
    public int createForRiskResult(JsonNode modelResult, DamageAnalysisRequest request) {
        if (!modelResult.path("notification_recommended").asBoolean(false)) {
            return 0;
        }

        RiskLevel level = toRiskLevel(modelResult.path("risk_level").asText());
        if (level == null) {
            return 0;
        }

        String region = request.region().trim();
        String district = blankToNull(request.district());
        String message = modelResult.path("message").asText("해당 지역의 안전 정보를 확인해 주세요.");
        String title = level == RiskLevel.HIGH ? "긴급 위험 안내" : "위험 변화 안내";

        List<DisasterNotification> notifications = userRepository.findAllByRegion(region).stream()
                .map(user -> new DisasterNotification(user.getId(), level, region, district, title, message))
                .toList();
        notificationRepository.saveAll(notifications);
        return notifications.size();
    }

    @Transactional(readOnly = true)
    public List<DisasterNotificationResponse> findMine(Long userId) {
        return notificationRepository.findAllByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(DisasterNotificationResponse::from)
                .toList();
    }

    /** 지역 지원금 지급 완료 알림. 기존 알림함에서 동일하게 조회된다. */
    @Transactional
    public void createGrantReceived(Long userId, long amount) {
        notificationRepository.save(new DisasterNotification(userId, RiskLevel.MEDIUM, "지원금", null,
                "지원금 지급 완료", "지원금 " + amount + "원이 들어왔어요."));
    }

    @Transactional
    public int createSatelliteRiskAlert(String region, String district, RiskLevel level, String message) {
        List<DisasterNotification> notifications = userRepository.findAllByRegionAndDistrict(region, district).stream()
                .map(user -> new DisasterNotification(user.getId(), level, region, district,
                        level == RiskLevel.HIGH ? "긴급 위험 안내" : "위성 위험 안내", message))
                .toList();
        notificationRepository.saveAll(notifications);
        return notifications.size();
    }

    private static RiskLevel toRiskLevel(String value) {
        try {
            return RiskLevel.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
