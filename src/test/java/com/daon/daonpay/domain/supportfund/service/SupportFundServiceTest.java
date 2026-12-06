package com.daon.daonpay.domain.supportfund.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.supportfund.entity.SupportFund;
import com.daon.daonpay.domain.supportfund.repository.SupportFundRepository;
import com.daon.daonpay.domain.user.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SupportFundServiceTest {

    @Test
    void grantCreatesReceivedNotificationForTheRecipient() {
        SupportFundRepository funds = mock(SupportFundRepository.class);
        UserRepository users = mock(UserRepository.class);
        DisasterNotificationService notifications = mock(DisasterNotificationService.class);
        SupportFundService service = new SupportFundService(funds, users, notifications, fixedClock());
        SupportFund fund = new SupportFund(7L);
        when(users.existsById(7L)).thenReturn(true);
        when(funds.findByUserIdForUpdate(7L)).thenReturn(Optional.of(fund));

        var response = service.grant(7L, 300_000L);

        assertThat(response.balance()).isEqualTo(300_000L);
        assertThat(response.expiresAt()).isEqualTo(LocalDate.of(2026, 12, 31));
        verify(notifications).createGrantReceived(7L, 300_000L);
    }

    @Test
    void grantUsesAdministratorSpecifiedExpiryDate() {
        SupportFundRepository funds = mock(SupportFundRepository.class);
        UserRepository users = mock(UserRepository.class);
        DisasterNotificationService notifications = mock(DisasterNotificationService.class);
        SupportFundService service = new SupportFundService(funds, users, notifications, fixedClock());
        SupportFund fund = new SupportFund(7L);
        LocalDate expiresAt = LocalDate.of(2027, 1, 15);
        when(users.existsById(7L)).thenReturn(true);
        when(funds.findByUserIdForUpdate(7L)).thenReturn(Optional.of(fund));

        var response = service.grant(7L, 300_000L, expiresAt);

        assertThat(response.expiresAt()).isEqualTo(expiresAt);
        verify(notifications).createGrantReceived(7L, 300_000L);
    }

    private static Clock fixedClock() {
        return Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC);
    }
}
