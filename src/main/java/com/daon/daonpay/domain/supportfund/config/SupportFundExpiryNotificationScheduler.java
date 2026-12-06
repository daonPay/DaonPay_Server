package com.daon.daonpay.domain.supportfund.config;

import com.daon.daonpay.domain.notification.entity.NotificationType;
import com.daon.daonpay.domain.notification.repository.DisasterNotificationRepository;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.supportfund.repository.SupportFundRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 매일 오전, 사용 기한이 정확히 7일 남았고 잔액이 있는 지원금 지갑을 안내한다.
 * 같은 날짜에 재시작하거나 스케줄이 재호출되어도 사용자별 알림은 한 번만 저장한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SupportFundExpiryNotificationScheduler {

    private static final ZoneId KOREA_STANDARD_TIME = ZoneId.of("Asia/Seoul");
    private static final int REMINDER_DAYS_BEFORE_EXPIRY = 7;

    private final SupportFundRepository supportFunds;
    private final DisasterNotificationRepository notifications;
    private final DisasterNotificationService notificationService;
    private final Clock clock;

    @Scheduled(cron = "${daonpay.notifications.grant-expiring-cron:0 0 9 * * *}", zone = "Asia/Seoul")
    @Transactional
    public int notifyFundsExpiringInSevenDays() {
        LocalDate today = LocalDate.now(clock.withZone(KOREA_STANDARD_TIME));
        LocalDate expiryDate = today.plusDays(REMINDER_DAYS_BEFORE_EXPIRY);
        Instant startOfToday = today.atStartOfDay(KOREA_STANDARD_TIME).toInstant();
        Instant startOfTomorrow = today.plusDays(1).atStartOfDay(KOREA_STANDARD_TIME).toInstant();

        int created = supportFunds.findByExpiresAtAndBalanceGreaterThan(expiryDate, 0L).stream()
                .filter(fund -> !notifications.existsByUserIdAndTypeAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                        fund.getUserId(), NotificationType.GRANT_EXPIRING, startOfToday, startOfTomorrow))
                .mapToInt(fund -> {
                    notificationService.createGrantExpiring(fund.getUserId(), expiryDate);
                    return 1;
                })
                .sum();

        log.info("지원금 만료 예정 알림 처리 완료: expiresAt={}, notificationsCreated={}", expiryDate, created);
        return created;
    }
}
