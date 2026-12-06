package com.daon.daonpay.domain.areagrant.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "area_grants", indexes = @Index(name = "idx_area_grants_status_created", columnList = "status,created_at"))
@Getter
@NoArgsConstructor
public class AreaGrant {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12) private AreaGrantSource source;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12) private AreaGrantStatus status;
    @Column(nullable = false, length = 50) private String region;
    @Column(nullable = false, length = 50) private String district;
    @Column(name = "disaster_type", length = 40) private String disasterType;
    @Column(name = "risk_level", length = 20) private String riskLevel;
    @Column(name = "program_name", length = 200) private String programName;
    @Column(name = "amount_per_person", nullable = false) private long amountPerPerson;
    @Column(name = "target_count", nullable = false) private int targetCount;
    @Column(name = "paid_count", nullable = false) private int paidCount;
    @Column(name = "total_amount", nullable = false) private long totalAmount;
    @Column(name = "detected_at") private Instant detectedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "reviewed_at") private Instant reviewedAt;

    public AreaGrant(AreaGrantSource source, AreaGrantStatus status, String region, String district,
                     String disasterType, String riskLevel, String programName, long amountPerPerson,
                     int targetCount, Instant detectedAt) {
        this.source = source; this.status = status; this.region = region; this.district = district;
        this.disasterType = disasterType; this.riskLevel = riskLevel; this.programName = programName;
        this.amountPerPerson = amountPerPerson; this.targetCount = targetCount;
        this.totalAmount = Math.multiplyExact(amountPerPerson, targetCount);
        this.detectedAt = detectedAt; this.createdAt = Instant.now();
    }
    public void markPaid(int paidCount) { this.status = AreaGrantStatus.PAID; this.paidCount = paidCount; this.reviewedAt = Instant.now(); }
    public void reject() { this.status = AreaGrantStatus.REJECTED; this.reviewedAt = Instant.now(); }
}
