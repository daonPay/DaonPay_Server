package com.daon.daonpay.domain.supportfund.dto.request;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Future;
import java.time.LocalDate;

/** 원 단위 지급 금액. 소수점 금액은 허용하지 않는다. */
public record SupportFundGrantRequest(
        @Positive long amount,
        /** 생략하면 지급일 기준 30일 후로 설정한다. */
        @Future LocalDate expiresAt) {
}
