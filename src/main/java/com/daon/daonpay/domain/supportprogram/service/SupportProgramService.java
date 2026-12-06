package com.daon.daonpay.domain.supportprogram.service;

import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramCreateRequest;
import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramSearchCondition;
import com.daon.daonpay.domain.supportprogram.dto.response.SupportProgramResponse;
import com.daon.daonpay.domain.supportprogram.entity.SupportProgram;
import com.daon.daonpay.domain.supportprogram.repository.SupportProgramRepository;
import com.daon.daonpay.domain.user.entity.User;
import com.daon.daonpay.domain.user.entity.Role;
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
    private final DisasterNotificationService notificationService;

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
        notifyEligibleUsers(saved);
        return SupportProgramResponse.from(saved);
    }

    /**
     * 추천 목록과 같은 판정식을 사용해, 새 지원사업의 실제 대상에게만 알림을 만든다.
     * 초기 데이터 시더는 이 서비스를 거치지 않아 서버 재시작 시 과거 사업 알림이
     * 대량 발송되지 않는다.
     */
    private void notifyEligibleUsers(SupportProgram program) {
        users.findAll().stream()
                .filter(user -> user.getRole() != Role.ADMIN)
                .filter(user -> program.isEligible(
                        user.getAge(),
                        user.getRegion(),
                        user.getIncomeBracket(),
                        user.getGender(),
                        user.getHouseholdHead(),
                        user.getChildrenCount()))
                .forEach(user -> notificationService.createNewBenefit(user.getId(), program.getName()));
    }

    private SupportProgram findProgram(Long id) {
        return programs.findById(id)
                .orElseThrow(() -> new CustomException(ErrorCode.RESOURCE_NOT_FOUND));
    }
}
