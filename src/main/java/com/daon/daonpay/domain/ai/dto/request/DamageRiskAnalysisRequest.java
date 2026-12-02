package com.daon.daonpay.domain.ai.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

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
        MultipartFile[] photos
) {
    public DamageAnalysisRequest toAnalysisRequest() {
        return new DamageAnalysisRequest(disasterType, region, district, floodHeightCm,
                estimatedDamageAmount, homeUninhabitable, urgentEvacuation, householdSize,
                incomeEligible, duplicateSupport, reportText);
    }
}
