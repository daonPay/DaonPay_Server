package com.daon.daonpay.domain.notification.repository;

import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import com.daon.daonpay.domain.notification.entity.NotificationType;
import com.daon.daonpay.domain.notification.entity.RiskLevel;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DisasterNotificationRepository extends JpaRepository<DisasterNotification, Long> {
    Page<DisasterNotification> findByUserId(Long userId, Pageable pageable);
    Page<DisasterNotification> findByUserIdAndRead(Long userId, boolean read, Pageable pageable);
    boolean existsByUserIdAndRegionAndDistrictAndRiskLevelAndCreatedAtAfter(
            Long userId, String region, String district, RiskLevel riskLevel, Instant createdAt);
    boolean existsByUserIdAndTypeAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
            Long userId, NotificationType type, Instant startInclusive, Instant endExclusive);
    Optional<DisasterNotification> findByIdAndUserId(Long id, Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update DisasterNotification n set n.read = true where n.userId = :userId and n.read = false")
    int markAllReadByUserId(@Param("userId") Long userId);
}
