package com.daon.daonpay.domain.areagrant.dto.response;

import com.daon.daonpay.domain.areagrant.entity.AreaGrant;
import java.time.Instant;

public record AreaGrantResponse(Long areaGrantId, String status, String source, String region, String district,
                                String disasterType, String riskLevel, long amountPerPerson, int targetCount,
                                int paidCount, long totalAmount, Instant detectedAt, Instant createdAt) {
    public static AreaGrantResponse from(AreaGrant grant) {
        return new AreaGrantResponse(grant.getId(), grant.getStatus().name(), grant.getSource().name(), grant.getRegion(),
                grant.getDistrict(), grant.getDisasterType(), grant.getRiskLevel(), grant.getAmountPerPerson(),
                grant.getTargetCount(), grant.getPaidCount(), grant.getTotalAmount(), grant.getDetectedAt(), grant.getCreatedAt());
    }
}
