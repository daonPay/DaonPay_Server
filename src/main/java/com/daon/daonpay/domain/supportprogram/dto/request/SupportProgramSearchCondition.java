package com.daon.daonpay.domain.supportprogram.dto.request;

import com.daon.daonpay.domain.user.entity.Gender;
import com.daon.daonpay.domain.user.entity.IncomeBracket;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** 목록과 조건 검색에 공통으로 사용하는 선택형 필터다. */
public record SupportProgramSearchCondition(
        @Size(max = 50) String region,
        @Size(max = 100) String keyword,
        @Min(0) @Max(130) Integer age,
        Gender gender,
        Boolean householdHead,
        @Min(0) @Max(20) Integer childrenCount,
        IncomeBracket incomeBracket) {
}
