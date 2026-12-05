package com.daon.daonpay.domain.supportprogram.dto.response;

import com.daon.daonpay.domain.supportprogram.entity.GenderRequirement;
import com.daon.daonpay.domain.supportprogram.entity.SupportProgram;
import com.daon.daonpay.domain.user.entity.IncomeBracket;

/** 목록과 상세 조회에서 같은 형태로 제공하는 지원사업 정보. */
public record SupportProgramResponse(
        Long id,
        String name,
        String region,
        int minAge,
        int maxAge,
        IncomeBracket maxIncomeBracket,
        String description,
        String eligibleTarget,
        String applicationConditions,
        String contact,
        GenderRequirement genderRequirement,
        boolean householdHeadRequired,
        int minChildren) {

    public static SupportProgramResponse from(SupportProgram program) {
        return new SupportProgramResponse(
                program.getId(),
                program.getName(),
                program.getRegion(),
                program.getMinAge(),
                program.getMaxAge(),
                program.getMaxIncomeBracket(),
                program.getDescription(),
                program.getEligibleTarget(),
                program.getApplicationConditions(),
                program.getContact(),
                program.getGenderRequirement() == null ? GenderRequirement.ANY : program.getGenderRequirement(),
                Boolean.TRUE.equals(program.getHouseholdHeadRequired()),
                program.getMinChildren() == null ? 0 : program.getMinChildren());
    }
}
