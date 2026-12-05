package com.daon.daonpay.domain.supportprogram.entity;

import com.daon.daonpay.domain.user.entity.Gender;

/** 지원사업이 요구하는 성별 조건. ANY는 성별 제한이 없음을 뜻한다. */
public enum GenderRequirement {
    ANY,
    FEMALE,
    MALE;

    public boolean matches(Gender gender) {
        return this == ANY
                || (this == FEMALE && gender == Gender.FEMALE)
                || (this == MALE && gender == Gender.MALE);
    }
}
