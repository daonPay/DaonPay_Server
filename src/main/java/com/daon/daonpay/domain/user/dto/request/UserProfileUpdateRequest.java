package com.daon.daonpay.domain.user.dto.request;

import com.daon.daonpay.domain.user.entity.IncomeBracket;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record UserProfileUpdateRequest(
        @Min(0) @Max(130) Integer age,
        @Size(max = 50) String region,
        @Size(max = 50) String district,
        @Min(1) @Max(7) Integer householdSize,
        @Min(0) Long monthlyIncome,
        IncomeBracket incomeBracket,
        @Size(max = 20) String gender,
        Boolean householdHead,
        @Min(0) Integer childrenCount) {
}
