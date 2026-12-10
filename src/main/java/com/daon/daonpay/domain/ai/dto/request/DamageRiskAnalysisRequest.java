package com.daon.daonpay.domain.ai.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record DamageRiskAnalysisRequest(
        @NotBlank @Size(max = 50) String disasterType,
        @NotBlank @Size(max = 50) String region,
        @Size(max = 100) String district,
        @PositiveOrZero Double floodHeightCm,
        @PositiveOrZero Double estimatedDamageAmount,
        boolean homeUninhabitable,
        boolean urgentEvacuation,
        @Min(1) @Max(30) Integer householdSize,
        boolean incomeEligible,
        boolean duplicateSupport,
        @Size(max = 5_000) String reportText,
        /** 관리자 화면의 시연용 예시 사진(의성 산불)으로 분석했는지. 시연 모드에서만 쓰인다. */
        boolean demoSample
) {
    public DamageAnalysisRequest toAnalysisRequest() {
        return new DamageAnalysisRequest(disasterType, region, district, floodHeightCm,
                estimatedDamageAmount, homeUninhabitable, urgentEvacuation, householdSize,
                incomeEligible, duplicateSupport, reportText);
    }
}
