package com.daon.daonpay.domain.areagrant.dto.request;

import com.daon.daonpay.domain.areagrant.entity.AreaGrantSource;
import jakarta.validation.constraints.*;

public record AreaGrantCreateRequest(
        @NotBlank @Size(max = 50) String region,
        @NotBlank @Size(max = 50) String district,
        @Size(max = 40) String disasterType,
        @Positive long amountPerPerson,
        @Size(max = 200) String programName,
        AreaGrantSource source,
        @Size(max = 20) String riskLevel) { }
