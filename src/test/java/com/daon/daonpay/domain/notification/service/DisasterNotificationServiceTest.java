package com.daon.daonpay.domain.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import com.daon.daonpay.domain.notification.repository.DisasterNotificationRepository;
import com.daon.daonpay.domain.user.entity.User;
import com.daon.daonpay.domain.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;

class DisasterNotificationServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final DisasterNotificationRepository notifications = mock(DisasterNotificationRepository.class);
    private final DisasterNotificationService service = new DisasterNotificationService(users, notifications);
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void createsOneNotificationPerUserForRecommendedHighRisk() throws Exception {
        User first = mock(User.class);
        User second = mock(User.class);
        when(first.getId()).thenReturn(1L);
        when(second.getId()).thenReturn(2L);
        when(users.findAllByRegion("Seoul")).thenReturn(List.of(first, second));

        int created = service.createForRiskResult(result("HIGH", true), request());

        assertThat(created).isEqualTo(2);
        verify(notifications).saveAll(org.mockito.ArgumentMatchers.<DisasterNotification>anyList());
    }

    @Test
    void doesNotCreateNotificationForLowRisk() throws Exception {
        int created = service.createForRiskResult(result("LOW", false), request());

        assertThat(created).isZero();
        verify(users, never()).findAllByRegion(any());
        verify(notifications, never()).saveAll(any());
    }

    @Test
    void doesNotCreateDuplicateForSameUserRegionAndRiskWithinOneHour() throws Exception {
        User user = mock(User.class);
        when(user.getId()).thenReturn(1L);
        when(users.findAllByRegion("Seoul")).thenReturn(List.of(user));
        when(notifications.existsByUserIdAndRegionAndDistrictAndRiskLevelAndCreatedAtAfter(
                org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.eq("Seoul"),
                org.mockito.ArgumentMatchers.eq("Gangnam"), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(true);

        int created = service.createForRiskResult(result("HIGH", true), request());

        assertThat(created).isZero();
        verify(notifications).saveAll(org.mockito.ArgumentMatchers.<DisasterNotification>anyList());
    }

    private DamageAnalysisRequest request() {
        return new DamageAnalysisRequest("flood", "Seoul", "Gangnam", 0.0, 0.0,
                false, false, null, false, false, "");
    }

    private com.fasterxml.jackson.databind.JsonNode result(String riskLevel, boolean recommended) throws Exception {
        return objectMapper.readTree("""
                {"risk_level":"%s","notification_recommended":%s,"message":"Safety message"}
                """.formatted(riskLevel, recommended));
    }
}
