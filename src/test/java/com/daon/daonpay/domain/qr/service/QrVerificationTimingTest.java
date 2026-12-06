package com.daon.daonpay.domain.qr.service;

import com.daon.daonpay.domain.qr.dto.request.QrVerifyRequest;
import com.daon.daonpay.domain.qr.entity.QrCode;
import com.daon.daonpay.domain.qr.entity.QrStatus;
import com.daon.daonpay.domain.qr.entity.QrVerification;
import com.daon.daonpay.domain.qr.entity.VerifyResult;
import com.daon.daonpay.domain.qr.repository.QrCodeRepository;
import com.daon.daonpay.domain.qr.repository.QrVerificationRepository;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.terminal.entity.Terminal;
import com.daon.daonpay.domain.terminal.service.TerminalService;
import com.daon.daonpay.domain.supportfund.service.SupportFundService;
import com.daon.daonpay.global.util.TokenHasher;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QrVerificationTimingTest {
    @Test
    void qrThatExpiresDuringLockAcquisitionIsNotConsumed() {
        var terminals = mock(TerminalService.class);
        var codes = mock(QrCodeRepository.class);
        var verifications = mock(QrVerificationRepository.class);
        var places = mock(PlaceAvailabilityChecker.class);
        var supportFunds = mock(SupportFundService.class);
        var notifications = mock(DisasterNotificationService.class);
        var clock = mock(Clock.class);
        var processor = new QrVerifyProcessor(terminals, codes, verifications, places, supportFunds, notifications, clock);
        var expires = Instant.parse("2026-11-23T00:00:01Z");
        String hash = TokenHasher.sha256Hex("token");
        var qr = new QrCode(1L, hash, expires, expires.minusSeconds(1));
        var terminal = mock(Terminal.class);

        when(terminals.authenticateLocked("terminal", "secret")).thenReturn(terminal);
        when(terminal.getId()).thenReturn(2L);
        when(terminal.getPlaceId()).thenReturn(3L);
        when(places.isAvailable(3L)).thenReturn(true);
        when(clock.instant()).thenReturn(expires.minusSeconds(1));
        when(codes.findByTokenHashForUpdate(hash)).thenAnswer(invocation -> {
            when(clock.instant()).thenReturn(expires);
            return Optional.of(qr);
        });
        when(verifications.saveAndFlush(any(QrVerification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var verification = processor.process("terminal", "secret", new QrVerifyRequest("request", "token", 10_000));
        assertThat(verification.getResult()).isEqualTo(VerifyResult.QR_EXPIRED);
        assertThat(qr.getStatus()).isEqualTo(QrStatus.ISSUED);
    }

    @Test
    void insufficientBalanceDoesNotConsumeQr() {
        var terminals = mock(TerminalService.class);
        var codes = mock(QrCodeRepository.class);
        var verifications = mock(QrVerificationRepository.class);
        var places = mock(PlaceAvailabilityChecker.class);
        var supportFunds = mock(SupportFundService.class);
        var notifications = mock(DisasterNotificationService.class);
        var clock = Clock.systemUTC();
        var processor = new QrVerifyProcessor(terminals, codes, verifications, places, supportFunds, notifications, clock);
        var now = Instant.now(clock);
        var qr = new QrCode(1L, TokenHasher.sha256Hex("token"), now.plusSeconds(60), now);
        var terminal = mock(Terminal.class);

        when(terminals.authenticateLocked("terminal", "secret")).thenReturn(terminal);
        when(terminal.getId()).thenReturn(2L);
        when(terminal.getPlaceId()).thenReturn(3L);
        when(codes.findByTokenHashForUpdate(TokenHasher.sha256Hex("token"))).thenReturn(Optional.of(qr));
        when(places.isAvailable(3L)).thenReturn(true);
        when(supportFunds.deductForPurchase(1L, 10_000)).thenReturn(null);
        when(verifications.saveAndFlush(any(QrVerification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var verification = processor.process("terminal", "secret", new QrVerifyRequest("request", "token", 10_000));

        assertThat(verification.getResult()).isEqualTo(VerifyResult.INSUFFICIENT_BALANCE);
        assertThat(qr.getStatus()).isEqualTo(QrStatus.ISSUED);
    }

    @Test
    void approvedPurchaseCreatesOnePaymentNotification() {
        var terminals = mock(TerminalService.class);
        var codes = mock(QrCodeRepository.class);
        var verifications = mock(QrVerificationRepository.class);
        var places = mock(PlaceAvailabilityChecker.class);
        var supportFunds = mock(SupportFundService.class);
        var notifications = mock(DisasterNotificationService.class);
        var now = Instant.parse("2026-12-06T05:30:00Z");
        var clock = Clock.fixed(now, java.time.ZoneOffset.UTC);
        var processor = new QrVerifyProcessor(terminals, codes, verifications, places, supportFunds, notifications, clock);
        var qr = new QrCode(7L, TokenHasher.sha256Hex("token"), now.plusSeconds(60), now);
        var terminal = mock(Terminal.class);

        when(terminals.authenticateLocked("terminal", "secret")).thenReturn(terminal);
        when(terminal.getId()).thenReturn(2L);
        when(terminal.getPlaceId()).thenReturn(3L);
        when(terminal.getName()).thenReturn("행복약국");
        when(codes.findByTokenHashForUpdate(TokenHasher.sha256Hex("token"))).thenReturn(Optional.of(qr));
        when(places.isAvailable(3L)).thenReturn(true);
        when(supportFunds.deductForPurchase(7L, 12_000)).thenReturn(88_000L);
        when(verifications.saveAndFlush(any(QrVerification.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var verification = processor.process("terminal", "secret", new QrVerifyRequest("request", "token", 12_000));

        assertThat(verification.getResult()).isEqualTo(VerifyResult.APPROVED);
        verify(notifications).createPaymentDone(7L, "행복약국", 12_000);
    }

    @Test
    void lastSeenFailureDoesNotHideCommittedVerification() {
        var terminals = mock(TerminalService.class);
        var processor = mock(QrVerifyProcessor.class);
        var verifications = mock(QrVerificationRepository.class);
        var service = new QrVerifyService(terminals, processor, verifications);
        var request = new QrVerifyRequest("request", "token", 10_000);
        when(processor.process("terminal", "secret", request)).thenReturn(new QrVerification(
                2L, "request", TokenHasher.sha256Hex("token"), 1L, 10_000, 20_000L,
                VerifyResult.APPROVED, Instant.EPOCH));
        doThrow(new DataAccessResourceFailureException("test failure")).when(terminals).touchLastSeen(2L);

        assertThat(service.verify("terminal", "secret", request).result()).isEqualTo(VerifyResult.APPROVED);
    }

    @Test
    void lastSeenFailureDoesNotHideRetrievedVerification() {
        var terminals = mock(TerminalService.class);
        var processor = mock(QrVerifyProcessor.class);
        var verifications = mock(QrVerificationRepository.class);
        var service = new QrVerifyService(terminals, processor, verifications);
        var terminal = mock(Terminal.class);
        when(terminals.checkCredentials("terminal", "secret")).thenReturn(terminal);
        when(terminal.getId()).thenReturn(2L);
        when(verifications.findByTerminalIdAndRequestId(2L, "request")).thenReturn(Optional.of(
                new QrVerification(2L, "request", TokenHasher.sha256Hex("token"), 1L,
                        10_000, 20_000L, VerifyResult.APPROVED, Instant.EPOCH)));
        doThrow(new DataAccessResourceFailureException("test failure")).when(terminals).touchLastSeen(2L);

        assertThat(service.findByRequestId("terminal", "secret", "REQUEST").result())
                .isEqualTo(VerifyResult.APPROVED);
    }
}
