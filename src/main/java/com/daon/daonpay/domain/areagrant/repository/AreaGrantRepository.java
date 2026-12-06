package com.daon.daonpay.domain.areagrant.repository;

import com.daon.daonpay.domain.areagrant.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;

public interface AreaGrantRepository extends JpaRepository<AreaGrant, Long> {
    Page<AreaGrant> findAllByStatusOrderByCreatedAtDesc(AreaGrantStatus status, Pageable pageable);
    Page<AreaGrant> findAllByOrderByCreatedAtDesc(Pageable pageable);
    boolean existsBySourceAndRegionAndDistrictAndCreatedAtAfter(AreaGrantSource source, String region, String district, Instant after);
}
