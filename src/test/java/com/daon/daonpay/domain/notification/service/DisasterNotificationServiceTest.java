package com.daon.daonpay.domain.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.notification.dto.response.DisasterNotificationResponse;
import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import com.daon.daonpay.domain.notification.entity.NotificationType;
import com.daon.daonpay.domain.notification.repository.DisasterNotificationRepository;
import com.daon.daonpay.domain.user.entity.User;
import com.daon.daonpay.domain.user.repository.UserRepository;
import com.daon.daonpay.global.exception.CustomException;
import com.daon.daonpay.global.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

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

    @Test
    void demoAnalysisAlsoNotifiesRequestingUserOutsideTheAnalysisRegion() throws Exception {
        when(users.findAllByRegion("Seoul")).thenReturn(List.of());

        int created = service.createForRiskResult(result("HIGH", true), request(), true, 99L);

        assertThat(created).isEqualTo(1);
        verify(notifications).saveAll(org.mockito.ArgumentMatchers.argThat(saved -> {
            var iterator = saved.iterator();
            return iterator.hasNext() && iterator.next().getUserId().equals(99L) && !iterator.hasNext();
        }));
    }

    @Test
    void returnsUnreadPageWithAccurateTotalElements() {
        DisasterNotification notification = new DisasterNotification(
                1L, NotificationType.GRANT_RECEIVED, "지원금 300,000원이 들어왔어요", "안내", "/benefits?tab=received");
        PageRequest requested = PageRequest.of(0, 6);
        when(notifications.findByUserIdAndRead(org.mockito.ArgumentMatchers.eq(1L),
                org.mockito.ArgumentMatchers.eq(false), any()))
                .thenReturn(new PageImpl<>(List.of(notification, notification, notification), requested, 3));

        var result = service.findMine(1L, false, requested);

        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getContent()).first().satisfies(response -> {
            assertThat(response.type()).isEqualTo(NotificationType.GRANT_RECEIVED);
            assertThat(response.title()).isEqualTo("지원금 300,000원이 들어왔어요");
            assertThat(response.isRead()).isFalse();
        });
    }

    @Test
    void marksAllUnreadNotificationsForTheCurrentUserOnly() {
        when(notifications.markAllReadByUserId(1L)).thenReturn(3);

        var result = service.markAllRead(1L);

        assertThat(result.updated()).isEqualTo(3);
        verify(notifications).markAllReadByUserId(1L);
    }

    @Test
    void createsGrantReceivedNotificationWithFrontEndLink() {
        ArgumentCaptor<DisasterNotification> captor = ArgumentCaptor.forClass(DisasterNotification.class);

        service.createGrantReceived(1L, 300_000);

        verify(notifications).save(captor.capture());
        DisasterNotification notification = captor.getValue();
        assertThat(notification.getType()).isEqualTo(NotificationType.GRANT_RECEIVED);
        assertThat(notification.getTitle()).isEqualTo("지원금 300,000원이 들어왔어요");
        assertThat(notification.getLink()).isEqualTo("/benefits?tab=received");
    }

    @Test
    void doesNotAllowReadingAnotherUsersNotification() {
        when(notifications.findByIdAndUserId(12L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markRead(1L, 12L))
                .isInstanceOf(CustomException.class)
                .extracting(error -> ((CustomException) error).getErrorCode())
                .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
    }

    @Test
    void createsPaymentNotificationWithFundHistoryLink() {
        ArgumentCaptor<DisasterNotification> captor = ArgumentCaptor.forClass(DisasterNotification.class);

        service.createPaymentDone(1L, "행복약국", 12_000);

        verify(notifications).save(captor.capture());
        DisasterNotification notification = captor.getValue();
        assertThat(notification.getType()).isEqualTo(NotificationType.PAYMENT_DONE);
        assertThat(notification.getTitle()).isEqualTo("행복약국에서 12,000원을 썼어요");
        assertThat(notification.getLink()).isEqualTo("/my/fund");
    }

    @Test
    void createsExpiryReminderWithFundHistoryLink() {
        ArgumentCaptor<DisasterNotification> captor = ArgumentCaptor.forClass(DisasterNotification.class);

        service.createGrantExpiring(1L, LocalDate.of(2026, 12, 31));

        verify(notifications).save(captor.capture());
        DisasterNotification notification = captor.getValue();
        assertThat(notification.getType()).isEqualTo(NotificationType.GRANT_EXPIRING);
        assertThat(notification.getTitle()).isEqualTo("지원금을 12월 31일까지 써 주세요");
        assertThat(notification.getLink()).isEqualTo("/my/fund");
    }

    @Test
    void createsNewBenefitWithBenefitsLink() {
        ArgumentCaptor<DisasterNotification> captor = ArgumentCaptor.forClass(DisasterNotification.class);

        service.createNewBenefit(1L, "침수 피해 긴급생활지원");

        verify(notifications).save(captor.capture());
        DisasterNotification notification = captor.getValue();
        assertThat(notification.getType()).isEqualTo(NotificationType.NEW_BENEFIT);
        assertThat(notification.getTitle()).isEqualTo("받을 수 있는 지원금이 새로 생겼어요");
        assertThat(notification.getContent()).contains("침수 피해 긴급생활지원");
        assertThat(notification.getLink()).isEqualTo("/benefits");
    }

    @Test
    void responseUsesTheFieldNamesRequestedByTheFrontEnd() throws Exception {
        DisasterNotificationResponse response = new DisasterNotificationResponse(
                12L, NotificationType.PAYMENT_DONE, "결제가 완료됐어요", "안내", "/my/fund", false, null);

        String json = objectMapper.findAndRegisterModules().writeValueAsString(response);

        assertThat(json).contains("\"notificationId\":12", "\"content\":\"안내\"", "\"isRead\":false")
                .doesNotContain("\"read\":false");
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
