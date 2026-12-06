package com.daon.daonpay.domain.supportfund.dto.response;

import com.daon.daonpay.domain.supportfund.entity.SupportFund;
import java.time.LocalDate;

public record SupportFundResponse(Long userId, long totalGranted, long balance, LocalDate expiresAt) {

    public static SupportFundResponse from(SupportFund fund) {
        return new SupportFundResponse(
                fund.getUserId(), fund.getTotalGranted(), fund.getBalance(), fund.getExpiresAt());
    }
}
