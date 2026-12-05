package com.daon.daonpay.domain.supportprogram.controller;

import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramSearchCondition;
import com.daon.daonpay.domain.supportprogram.dto.response.SupportProgramResponse;
import com.daon.daonpay.domain.supportprogram.service.SupportProgramService;
import com.daon.daonpay.global.jwt.AuthUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/support-programs")
@RequiredArgsConstructor
public class SupportProgramController {

    private final SupportProgramService service;

    /**
     * 지원사업 목록과 선택 조건 검색.
     * 모든 query parameter는 선택값이라 기존의 region, keyword 호출과 호환된다.
     */
    @GetMapping
    public List<SupportProgramResponse> search(
            @Valid @ModelAttribute SupportProgramSearchCondition condition) {
        return service.search(condition);
    }

    @GetMapping("/recommendations/me")
    public List<SupportProgramResponse> recommend(
            @AuthenticationPrincipal AuthUser user) {
        return service.recommend(user.userId());
    }

    @GetMapping("/{id}")
    public SupportProgramResponse get(@PathVariable @Positive Long id) {
        return service.get(id);
    }
}
