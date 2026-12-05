package com.daon.daonpay.domain.notification.repository;

import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import com.daon.daonpay.domain.notification.entity.RiskLevel;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisasterNotificationRepository extends JpaRepository<DisasterNotification, Long> {
    List<DisasterNotification> findAllByUserIdOrderByCreatedAtDesc(Long userId);
    boolean existsByUserIdAndRegionAndDistrictAndRiskLevelAndCreatedAtAfter(
            Long userId, String region, String district, RiskLevel riskLevel, Instant createdAt);
    Optional<DisasterNotification> findByIdAndUserId(Long id, Long userId);
}
