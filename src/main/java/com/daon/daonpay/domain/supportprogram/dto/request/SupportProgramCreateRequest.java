package com.daon.daonpay.domain.supportprogram.dto.request;

import com.daon.daonpay.domain.supportprogram.entity.GenderRequirement;
import com.daon.daonpay.domain.user.entity.IncomeBracket;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 관리자 또는 공공데이터 동기화 작업이 지원사업을 등록할 때 사용하는 입력 DTO. */
public record SupportProgramCreateRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 50) String region,
        @NotNull @Min(0) @Max(130) Integer minAge,
        @NotNull @Min(0) @Max(130) Integer maxAge,
        @NotNull IncomeBracket maxIncomeBracket,
        @NotBlank @Size(max = 2_000) String description,
        @NotBlank @Size(max = 500) String eligibleTarget,
        @NotBlank @Size(max = 2_000) String applicationConditions,
        @NotBlank @Size(max = 200) String contact,
        GenderRequirement genderRequirement,
        Boolean householdHeadRequired,
        @Min(0) @Max(20) Integer minChildren) {

    @AssertTrue(message = "최소 연령은 최대 연령보다 클 수 없습니다.")
    public boolean isAgeRangeValid() {
        return minAge == null || maxAge == null || minAge <= maxAge;
    }
}
