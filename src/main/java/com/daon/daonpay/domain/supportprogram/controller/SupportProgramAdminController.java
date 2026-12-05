package com.daon.daonpay.domain.supportprogram.controller;

import com.daon.daonpay.domain.supportprogram.dto.request.SupportProgramCreateRequest;
import com.daon.daonpay.domain.supportprogram.dto.response.SupportProgramResponse;
import com.daon.daonpay.domain.supportprogram.service.SupportProgramService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 공공데이터 동기화 또는 관리자가 검증된 지원사업을 등록하는 관리자 API. */
@RestController
@RequestMapping("/api/admin/support-programs")
@RequiredArgsConstructor
public class SupportProgramAdminController {

    private final SupportProgramService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SupportProgramResponse create(@Valid @RequestBody SupportProgramCreateRequest request) {
        return service.create(request);
    }
}
