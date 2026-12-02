package com.daon.daonpay.domain.supportprogram.dto.response;
import com.daon.daonpay.domain.supportprogram.entity.SupportProgram; import com.daon.daonpay.domain.user.entity.IncomeBracket;
public record SupportProgramResponse(Long id,String name,String region,int minAge,int maxAge,IncomeBracket maxIncomeBracket,String description){public static SupportProgramResponse from(SupportProgram p){return new SupportProgramResponse(p.getId(),p.getName(),p.getRegion(),p.getMinAge(),p.getMaxAge(),p.getMaxIncomeBracket(),p.getDescription());}}
