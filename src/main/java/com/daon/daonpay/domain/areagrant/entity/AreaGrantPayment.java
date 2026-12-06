package com.daon.daonpay.domain.areagrant.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "area_grant_payments", uniqueConstraints = @UniqueConstraint(name = "uk_area_grant_payments_grant_user", columnNames = {"area_grant_id", "user_id"}))
@NoArgsConstructor
public class AreaGrantPayment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "area_grant_id", nullable = false) private Long areaGrantId;
    @Column(name = "user_id", nullable = false) private Long userId;
    @Column(nullable = false) private long amount;
    @Column(name = "paid_at", nullable = false) private Instant paidAt;
    public AreaGrantPayment(Long areaGrantId, Long userId, long amount) { this.areaGrantId = areaGrantId; this.userId = userId; this.amount = amount; this.paidAt = Instant.now(); }
}
