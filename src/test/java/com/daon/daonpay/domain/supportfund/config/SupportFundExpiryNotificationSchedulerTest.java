package com.daon.daonpay.domain.supportfund.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.notification.entity.NotificationType;
import com.daon.daonpay.domain.notification.repository.DisasterNotificationRepository;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.supportfund.entity.SupportFund;
import com.daon.daonpay.domain.supportfund.repository.SupportFundRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class SupportFundExpiryNotificationSchedulerTest {

    private final SupportFundRepository funds = mock(SupportFundRepository.class);
    private final DisasterNotificationRepository notifications = mock(DisasterNotificationRepository.class);
    private final DisasterNotificationService notificationService = mock(DisasterNotificationService.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-06T00:00:00Z"), ZoneOffset.UTC);
    private final SupportFundExpiryNotificationScheduler scheduler =
            new SupportFundExpiryNotificationScheduler(funds, notifications, notificationService, clock);

    @Test
    void createsOneReminderForFundExpiringInSevenDaysWithBalance() {
        LocalDate expiryDate = LocalDate.of(2026, 12, 13);
        SupportFund fund = new SupportFund(7L);
        fund.grant(30_000L, expiryDate);
        when(funds.findByExpiresAtAndBalanceGreaterThan(expiryDate, 0L)).thenReturn(List.of(fund));
        when(notifications.existsByUserIdAndTypeAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                eq(7L), eq(NotificationType.GRANT_EXPIRING), any(), any())).thenReturn(false);

        int created = scheduler.notifyFundsExpiringInSevenDays();

        assertThat(created).isEqualTo(1);
        verify(notificationService).createGrantExpiring(7L, expiryDate);
    }

    @Test
    void skipsAlreadySentReminderOnTheSameDay() {
        LocalDate expiryDate = LocalDate.of(2026, 12, 13);
        SupportFund fund = new SupportFund(7L);
        fund.grant(30_000L, expiryDate);
        when(funds.findByExpiresAtAndBalanceGreaterThan(expiryDate, 0L)).thenReturn(List.of(fund));
        when(notifications.existsByUserIdAndTypeAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                eq(7L), eq(NotificationType.GRANT_EXPIRING), any(), any())).thenReturn(true);

        int created = scheduler.notifyFundsExpiringInSevenDays();

        assertThat(created).isZero();
        verify(notificationService, never()).createGrantExpiring(any(), any());
    }
}
