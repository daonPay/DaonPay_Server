package com.daon.daonpay.domain.supportprogram.service;

import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramCreateRequest;
import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramSearchCondition;
import com.daon.daonpay.domain.supportprogram.dto.response.SupportProgramResponse;
import com.daon.daonpay.domain.supportprogram.entity.SupportProgram;
import com.daon.daonpay.domain.supportprogram.repository.SupportProgramRepository;
import com.daon.daonpay.domain.user.entity.User;
import com.daon.daonpay.domain.user.repository.UserRepository;
import com.daon.daonpay.global.exception.CustomException;
import com.daon.daonpay.global.exception.ErrorCode;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SupportProgramService {

    private final SupportProgramRepository programs;
    private final UserRepository users;

    public List<SupportProgramResponse> search(SupportProgramSearchCondition condition) {
        return programs.findByActiveTrue().stream()
                .filter(program -> program.matches(condition))
                .map(SupportProgramResponse::from)
                .toList();
    }

    public SupportProgramResponse get(Long id) {
        return SupportProgramResponse.from(findProgram(id));
    }

    public List<SupportProgramResponse> recommend(Long userId) {
        User user = users.findById(userId)
                .orElseThrow(() -> new CustomException(ErrorCode.RESOURCE_NOT_FOUND));

        return programs.findByActiveTrue().stream()
                .filter(program -> program.isEligible(
                        user.getAge(),
                        user.getRegion(),
                        user.getIncomeBracket(),
                        user.getGender(),
                        user.getHouseholdHead(),
                        user.getChildrenCount()))
                .map(SupportProgramResponse::from)
                .toList();
    }

    @Transactional
    public SupportProgramResponse create(SupportProgramCreateRequest request) {
        if (programs.existsByName(request.name().trim())) {
            throw new CustomException(ErrorCode.DUPLICATE_RESOURCE);
        }
        SupportProgram saved = programs.save(SupportProgram.create(request));
        return SupportProgramResponse.from(saved);
    }

    private SupportProgram findProgram(Long id) {
        return programs.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.RESOURCE_NOT_FOUND));
    }
}
