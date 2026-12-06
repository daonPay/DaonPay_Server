package com.daon.daonpay.domain.supportfund.service;

import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.supportfund.dto.response.SupportFundResponse;
import com.daon.daonpay.domain.supportfund.entity.SupportFund;
import com.daon.daonpay.domain.supportfund.repository.SupportFundRepository;
import com.daon.daonpay.domain.user.repository.UserRepository;
import com.daon.daonpay.global.exception.CustomException;
import com.daon.daonpay.global.exception.ErrorCode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SupportFundService {

    private static final ZoneId KOREA_STANDARD_TIME = ZoneId.of("Asia/Seoul");
    private static final int DEFAULT_EXPIRY_DAYS = 30;

    private final SupportFundRepository supportFundRepository;
    private final UserRepository userRepository;
    private final DisasterNotificationService notificationService;
    private final Clock clock;

    @Transactional
    public SupportFundResponse grant(Long userId, long amount) {
        return grant(userId, amount, null);
    }

    /**
     * 지급과 함께 지갑 사용 기한을 설정한다. 기한을 생략하면 시연 정책상 지급일로부터
     * 30일 뒤로 정한다.
     */
    @Transactional
    public SupportFundResponse grant(Long userId, long amount, LocalDate expiresAt) {
        if (amount <= 0) {
            throw new CustomException(ErrorCode.INVALID_SUPPORT_FUND_AMOUNT);
        }
        if (!userRepository.existsById(userId)) {
            throw new CustomException(ErrorCode.RESOURCE_NOT_FOUND);
        }

        SupportFund fund = supportFundRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> supportFundRepository.save(new SupportFund(userId)));
        try {
            fund.grant(amount, resolveExpiresAt(expiresAt));
        } catch (ArithmeticException e) {
            throw new CustomException(ErrorCode.INVALID_SUPPORT_FUND_AMOUNT);
        }
        notificationService.createGrantReceived(userId, amount);
        return SupportFundResponse.from(fund);
    }

    @Transactional(readOnly = true)
    public SupportFundResponse getMine(Long userId) {
        SupportFund fund = supportFundRepository.findByUserId(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.SUPPORT_FUND_NOT_FOUND));
        return SupportFundResponse.from(fund);
    }

    /**
     * QR 결제 트랜잭션에 참여해 잔액을 비관적 잠금으로 차감한다.
     * 지갑이 없거나 잔액이 모자라면 false를 반환하며 상태를 바꾸지 않는다.
     */
    @Transactional
    public Long deductForPurchase(Long userId, long amount) {
        if (amount <= 0) {
            throw new CustomException(ErrorCode.INVALID_SUPPORT_FUND_AMOUNT);
        }
        SupportFund fund = supportFundRepository.findByUserIdForUpdate(userId).orElse(null);
        if (fund == null || !fund.deduct(amount)) {
            return null;
        }
        return fund.getBalance();
    }

    private LocalDate resolveExpiresAt(LocalDate requestedExpiry) {
        LocalDate today = LocalDate.now(clock.withZone(KOREA_STANDARD_TIME));
        LocalDate expiresAt = requestedExpiry == null ? today.plusDays(DEFAULT_EXPIRY_DAYS) : requestedExpiry;
        if (!expiresAt.isAfter(today)) {
            throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
        }
        return expiresAt;
    }
}
