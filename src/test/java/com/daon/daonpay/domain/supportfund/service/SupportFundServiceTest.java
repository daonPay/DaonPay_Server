package com.daon.daonpay.domain.supportfund.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.supportfund.entity.SupportFund;
import com.daon.daonpay.domain.supportfund.repository.SupportFundRepository;
import com.daon.daonpay.domain.user.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SupportFundServiceTest {

    @Test
    void grantCreatesReceivedNotificationForTheRecipient() {
        SupportFundRepository funds = mock(SupportFundRepository.class);
        UserRepository users = mock(UserRepository.class);
        DisasterNotificationService notifications = mock(DisasterNotificationService.class);
        SupportFundService service = new SupportFundService(funds, users, notifications);
        SupportFund fund = new SupportFund(7L);
        when(users.existsById(7L)).thenReturn(true);
        when(funds.findByUserIdForUpdate(7L)).thenReturn(Optional.of(fund));

        var response = service.grant(7L, 300_000L);

        assertThat(response.balance()).isEqualTo(300_000L);
        verify(notifications).createGrantReceived(7L, 300_000L);
    }
}
