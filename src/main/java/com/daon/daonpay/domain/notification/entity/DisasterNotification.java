package com.daon.daonpay.domain.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 위험 분석 결과로 생성되는 사용자별 안내 알림. */
@Entity
@Table(name = "disaster_notifications", indexes = {
        @Index(name = "idx_disaster_notifications_user_created", columnList = "user_id, created_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DisasterNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RiskLevel riskLevel;

    @Column(nullable = false, length = 50)
    private String region;

    @Column(length = 100)
    private String district;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public DisasterNotification(Long userId, RiskLevel riskLevel, String region, String district, String title, String message) {
        this.userId = userId;
        this.riskLevel = riskLevel;
        this.region = region;
        this.district = district;
        this.title = title;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public void markRead() {
        this.read = true;
    }
}
