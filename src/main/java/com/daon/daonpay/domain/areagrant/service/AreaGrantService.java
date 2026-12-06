package com.daon.daonpay.domain.areagrant.service;

import com.daon.daonpay.domain.areagrant.dto.request.*;
import com.daon.daonpay.domain.areagrant.dto.response.*;
import com.daon.daonpay.domain.areagrant.entity.*;
import com.daon.daonpay.domain.areagrant.repository.AreaGrantRepository;
import com.daon.daonpay.domain.user.entity.User;
import com.daon.daonpay.domain.user.repository.UserRepository;
import com.daon.daonpay.global.exception.CustomException;
import com.daon.daonpay.global.exception.ErrorCode;
import java.util.List;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AreaGrantService {
    private final AreaGrantRepository areaGrantRepository;
    private final UserRepository userRepository;
    private final AreaGrantPayoutService payoutService;

    @Transactional(readOnly = true)
    public AreaGrantPreviewResponse preview(String region, String district) {
        String normalizedRegion = required(region); String normalizedDistrict = required(district);
        return new AreaGrantPreviewResponse(normalizedRegion, normalizedDistrict,
                userRepository.findAllByRegionAndDistrict(normalizedRegion, normalizedDistrict).size());
    }

    @Transactional
    public AreaGrantResponse create(AreaGrantCreateRequest request) {
        AreaGrantSource source = request.source() == null ? AreaGrantSource.MANUAL : request.source();
        List<User> targets = userRepository.findAllByRegionAndDistrict(required(request.region()), required(request.district()));
        AreaGrant grant = areaGrantRepository.save(new AreaGrant(source,
                source == AreaGrantSource.MANUAL ? AreaGrantStatus.PENDING : AreaGrantStatus.PENDING,
                required(request.region()), required(request.district()), request.disasterType(), request.riskLevel(),
                request.programName(), request.amountPerPerson(), targets.size(), null));
        // 관리자 직접 지급은 생성과 동시에 지급한다. 위성 건은 자동 운영 서비스가 autoApply를 판단한다.
        if (source == AreaGrantSource.MANUAL) pay(grant, targets);
        return AreaGrantResponse.from(grant);
    }

    /** 위성 감지 건 생성. 7일 이내 같은 지역 감지 건은 중복 생성하지 않는다. */
    @Transactional
    public AreaGrantResponse createSatellite(String region, String district, String disasterType, String riskLevel,
                                              long amountPerPerson, boolean autoApply, Instant detectedAt) {
        String normalizedRegion = required(region); String normalizedDistrict = required(district);
        if (areaGrantRepository.existsBySourceAndRegionAndDistrictAndCreatedAtAfter(AreaGrantSource.SATELLITE,
                normalizedRegion, normalizedDistrict, Instant.now().minusSeconds(7 * 24 * 60 * 60))) return null;
        List<User> targets = userRepository.findAllByRegionAndDistrict(normalizedRegion, normalizedDistrict);
        AreaGrant grant = areaGrantRepository.save(new AreaGrant(AreaGrantSource.SATELLITE, AreaGrantStatus.PENDING,
                normalizedRegion, normalizedDistrict, disasterType, riskLevel, "위성 감지 긴급 지원금",
                amountPerPerson, targets.size(), detectedAt));
        if (autoApply) pay(grant, targets);
        return AreaGrantResponse.from(grant);
    }

    @Transactional(readOnly = true)
    public Page<AreaGrantResponse> find(AreaGrantStatus status, Pageable pageable) {
        Page<AreaGrant> grants = status == null ? areaGrantRepository.findAllByOrderByCreatedAtDesc(pageable)
                : areaGrantRepository.findAllByStatusOrderByCreatedAtDesc(status, pageable);
        return grants.map(AreaGrantResponse::from);
    }

    @Transactional
    public AreaGrantResponse review(Long id, AreaGrantReviewRequest request) {
        AreaGrant grant = areaGrantRepository.findById(id).orElseThrow(() -> new CustomException(ErrorCode.RESOURCE_NOT_FOUND));
        if (grant.getStatus() != AreaGrantStatus.PENDING) throw new CustomException(ErrorCode.DATA_CONFLICT);
        if (request.approved()) pay(grant, userRepository.findAllByRegionAndDistrict(grant.getRegion(), grant.getDistrict()));
        else grant.reject();
        return AreaGrantResponse.from(grant);
    }

    private void pay(AreaGrant grant, List<User> targets) {
        int paid = 0;
        for (User user : targets) {
            try {
                if (payoutService.payOne(grant, user)) paid++;
            } catch (RuntimeException ignored) {
                // 한 회원의 지갑/알림 오류가 다른 대상 지급을 막지 않는다.
            }
        }
        grant.markPaid(paid);
    }

    private static String required(String value) {
        if (value == null || value.isBlank()) throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
        return value.trim();
    }
}
