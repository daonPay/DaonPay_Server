package com.daon.daonpay.domain.notification.service;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.notification.dto.response.DisasterNotificationResponse;
import com.daon.daonpay.domain.notification.dto.response.NotificationReadAllResponse;
import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import com.daon.daonpay.domain.notification.entity.NotificationType;
import com.daon.daonpay.domain.notification.entity.RiskLevel;
import com.daon.daonpay.domain.notification.repository.DisasterNotificationRepository;
import com.daon.daonpay.domain.user.repository.UserRepository;
import com.daon.daonpay.global.exception.CustomException;
import com.daon.daonpay.global.exception.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DisasterNotificationService {

    private static final DateTimeFormatter KOREAN_DATE = DateTimeFormatter.ofPattern("M월 d일");

    private final UserRepository userRepository;
    private final DisasterNotificationRepository notificationRepository;

    /** 모델이 위험 안내를 권고한 경우에만 분석 지역의 모든 사용자에게 DB 알림을 만든다. */
    @Transactional
    public int createForRiskResult(JsonNode modelResult, DamageAnalysisRequest request) {
        return createForRiskResult(modelResult, request, false, null);
    }

    /** skipDuplicateCheck: 시연용 예시 분석은 1시간 안에 다시 돌려도 알림을 보낸다. */
    @Transactional
    public int createForRiskResult(JsonNode modelResult, DamageAnalysisRequest request, boolean skipDuplicateCheck) {
        return createForRiskResult(modelResult, request, skipDuplicateCheck, null);
    }

    /**
     * 시연은 요청자의 프로필 지역과 분석 지역이 달라도 결과를 즉시 확인할 수 있어야 한다.
     * 지역 기반 수신 대상은 그대로 유지하되, 시연 요청자만 한 번 더 포함한다.
     */
    @Transactional
    public int createForRiskResult(JsonNode modelResult, DamageAnalysisRequest request, boolean skipDuplicateCheck,
                                   Long requestingUserId) {
        if (!modelResult.path("notification_recommended").asBoolean(false)) {
            return 0;
        }

        RiskLevel level = toRiskLevel(modelResult.path("risk_level").asText());
        if (level == null) {
            return 0;
        }

        String region = request.region().trim();
        String district = blankToEmpty(request.district());
        String message = modelResult.path("message").asText("해당 지역의 안전 정보를 확인해 주세요.");
        String title = level == RiskLevel.HIGH ? "긴급 위험 안내" : "위험 변화 안내";

        Instant duplicateThreshold = Instant.now().minus(Duration.ofHours(1));
        List<DisasterNotification> notifications = new ArrayList<>(userRepository.findAllByRegion(region).stream()
                .filter(user -> skipDuplicateCheck || !notificationRepository.existsByUserIdAndRegionAndDistrictAndRiskLevelAndCreatedAtAfter(
                        user.getId(), region, district, level, duplicateThreshold))
                .map(user -> new DisasterNotification(user.getId(), level, region, district, title, message))
                .toList());
        if (requestingUserId != null && notifications.stream().noneMatch(n -> requestingUserId.equals(n.getUserId()))) {
            notifications.add(new DisasterNotification(requestingUserId, level, region, district, title, message));
        }
        notificationRepository.saveAll(notifications);
        return notifications.size();
    }

    /**
     * 로그인한 사용자 알림만 최신순으로 반환한다. 미읽음 필터를 적용해도 Page의 totalElements는
     * 필터 결과 전체 수이므로, 프론트의 헤더 배지에 그대로 사용할 수 있다.
     */
    @Transactional(readOnly = true)
    public Page<DisasterNotificationResponse> findMine(Long userId, Boolean isRead, Pageable pageable) {
        Pageable sortedPage = PageRequest.of(
                pageable.getPageNumber(), pageable.getPageSize(), Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<DisasterNotification> notifications = isRead == null
                ? notificationRepository.findByUserId(userId, sortedPage)
                : notificationRepository.findByUserIdAndRead(userId, isRead, sortedPage);
        return notifications.map(DisasterNotificationResponse::from);
    }

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        DisasterNotification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new CustomException(ErrorCode.RESOURCE_NOT_FOUND));
        notification.markRead();
    }

    @Transactional
    public NotificationReadAllResponse markAllRead(Long userId) {
        return new NotificationReadAllResponse(notificationRepository.markAllReadByUserId(userId));
    }

    /** 관리자·지역 지급을 포함해 지원금이 실제 지갑에 적립된 직후 호출한다. */
    @Transactional
    public void createGrantReceived(Long userId, long amount) {
        String formattedAmount = String.format(Locale.KOREA, "%,d", amount);
        create(userId, NotificationType.GRANT_RECEIVED,
                "지원금 " + formattedAmount + "원이 들어왔어요",
                "지원금을 안전하게 사용해 주세요.",
                "/benefits?tab=received");
    }

    /** QR 결제가 승인되고 지원금 잔액이 차감된 같은 트랜잭션 안에서 호출한다. */
    @Transactional
    public void createPaymentDone(Long userId, String placeName, long amount) {
        String formattedAmount = String.format(Locale.KOREA, "%,d", amount);
        String safePlaceName = placeName == null || placeName.isBlank() ? "사용처" : placeName.trim();
        create(userId, NotificationType.PAYMENT_DONE,
                safePlaceName + "에서 " + formattedAmount + "원을 썼어요",
                "결제가 완료됐어요.",
                "/my/fund");
    }

    /** 지원금 사용 기한이 7일 남은 사용자에게 보내는 하루 한 번의 안내다. */
    @Transactional
    public void createGrantExpiring(Long userId, LocalDate expiresAt) {
        create(userId, NotificationType.GRANT_EXPIRING,
                "지원금을 " + expiresAt.format(KOREAN_DATE) + "까지 써 주세요",
                "남은 지원금을 기한 안에 사용해 주세요.",
                "/my/fund");
    }

    /** 새로 등록된 지원사업 조건에 맞는 사용자에게 보내는 추천 안내다. */
    @Transactional
    public void createNewBenefit(Long userId, String programName) {
        create(userId, NotificationType.NEW_BENEFIT,
                "받을 수 있는 지원금이 새로 생겼어요",
                "새로 등록된 '" + programName + "'을 확인해 보세요.",
                "/benefits");
    }

    private void create(Long userId, NotificationType type, String title, String content, String link) {
        notificationRepository.save(new DisasterNotification(userId, type, title, content, link));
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

    private static String blankToEmpty(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }
}
