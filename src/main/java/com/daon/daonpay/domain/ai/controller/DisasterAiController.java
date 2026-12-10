package com.daon.daonpay.domain.ai.controller;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.ai.dto.request.DamageRiskAnalysisRequest;
import com.daon.daonpay.domain.ai.service.DisasterAiService;
import com.daon.daonpay.global.jwt.AuthUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/ai/damage")
@RequiredArgsConstructor
public class DisasterAiController {

    private final DisasterAiService disasterAiService;

    @PostMapping(value = "/analyze", produces = MediaType.APPLICATION_JSON_VALUE)
    public String analyze(@Valid @RequestBody DamageAnalysisRequest request) {
        return disasterAiService.analyze(request).toString();
    }

    @PostMapping(value = "/risk/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public String analyzeRisk(
            @AuthenticationPrincipal AuthUser authUser,
            @Valid @ModelAttribute DamageRiskAnalysisRequest request,
            @RequestParam("photos") MultipartFile[] photos
    ) {
        return disasterAiService.analyzeRisk(
                request.toAnalysisRequest(), photos, request.demoSample(), authUser.userId()).toString();
    }
}
