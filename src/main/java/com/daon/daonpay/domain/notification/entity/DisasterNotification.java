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

/**
 * 사용자별 알림함 항목.
 *
 * <p>기존 재난 알림 테이블을 그대로 확장해 지원금·결제 알림도 한곳에 저장한다.
 * 따라서 이미 생성된 재난 알림도 새 알림 API에서 계속 조회할 수 있다.</p>
 */
@Entity
@Table(name = "disaster_notifications", indexes = {
        @Index(name = "idx_disaster_notifications_user_created", columnList = "user_id, created_at"),
        @Index(name = "idx_disaster_notifications_user_read_created", columnList = "user_id, is_read, created_at")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DisasterNotification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    /** 기존 행과의 무중단 호환을 위해 nullable로 두되, 새 행은 항상 값을 저장한다. */
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private NotificationType type;

    // 재난 알림에서만 사용하는 상세 정보. 지원금·결제 알림에는 기본값을 저장한다.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RiskLevel riskLevel;

    @Column(nullable = false, length = 50)
    private String region;

    @Column(length = 100)
    private String district;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(name = "message", nullable = false, length = 500)
    private String content;

    @Column(length = 250)
    private String link;

    @Column(name = "is_read", nullable = false)
    private boolean read;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public DisasterNotification(Long userId, RiskLevel riskLevel, String region, String district, String title, String message) {
        this(userId, NotificationType.DISASTER_ALERT, riskLevel, region, district, title, message, "/shelters");
    }

    public DisasterNotification(Long userId, NotificationType type, String title, String content, String link) {
        this(userId, type, RiskLevel.MEDIUM, "", "", title, content, link);
    }

    private DisasterNotification(Long userId, NotificationType type, RiskLevel riskLevel,
                                 String region, String district, String title, String content, String link) {
        this.userId = userId;
        this.type = type;
        this.riskLevel = riskLevel;
        this.region = region;
        this.district = district;
        this.title = title;
        this.content = content;
        this.link = link;
        this.createdAt = Instant.now();
    }

    public void markRead() {
        this.read = true;
    }
}
