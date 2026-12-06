package com.daon.daonpay.domain.areagrant.controller;

import com.daon.daonpay.domain.areagrant.dto.request.*;
import com.daon.daonpay.domain.areagrant.dto.response.*;
import com.daon.daonpay.domain.areagrant.entity.AreaGrantStatus;
import com.daon.daonpay.domain.areagrant.service.AreaGrantService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/area-grants")
@RequiredArgsConstructor
public class AreaGrantAdminController {
    private final AreaGrantService service;
    @GetMapping("/preview") public AreaGrantPreviewResponse preview(@RequestParam String region, @RequestParam String district) { return service.preview(region, district); }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public AreaGrantResponse create(@Valid @RequestBody AreaGrantCreateRequest request) { return service.create(request); }
    @GetMapping public Page<AreaGrantResponse> find(@RequestParam(required = false) AreaGrantStatus status, Pageable pageable) { return service.find(status, pageable); }
    @PatchMapping("/{id}/review") public AreaGrantResponse review(@PathVariable Long id, @Valid @RequestBody AreaGrantReviewRequest request) { return service.review(id, request); }
}
