package com.daon.daonpay.domain.automation.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "automation_jobs")
@Getter @NoArgsConstructor
public class AutomationJob {
    @Id @Column(length = 30) private String job;
    @Column(nullable = false) private boolean enabled = true;
    @Column(nullable = false, length = 1000) private String regions = "[\"경상북도 의성군\"]";
    @Column(name = "auto_apply", nullable = false) private boolean autoApply;
    @Column(name = "amount_per_person", nullable = false) private long amountPerPerson = 300000;
    @Column(name = "min_risk_level", nullable = false, length = 10) private String minRiskLevel = "HIGH";
    @Column(name = "last_run_at") private Instant lastRunAt;
    @Column(name = "last_result", length = 1000) private String lastResult;
    @Column(name = "last_error", length = 2000) private String lastError;
    @Column(name = "total_managed", nullable = false) private long totalManaged;
    public AutomationJob(String job) { this.job = job; }
    public void update(Boolean enabled, String regions, Boolean autoApply, Long amountPerPerson, String minRiskLevel) {
        if (enabled != null) this.enabled = enabled;
        if (regions != null && !regions.isBlank()) this.regions = regions;
        if (autoApply != null) this.autoApply = autoApply;
        if (amountPerPerson != null && amountPerPerson > 0) this.amountPerPerson = amountPerPerson;
        if (minRiskLevel != null && (minRiskLevel.equals("MEDIUM") || minRiskLevel.equals("HIGH"))) this.minRiskLevel = minRiskLevel;
    }
    public void complete(int added, long managed) { this.lastRunAt = Instant.now(); this.lastResult = "{\"added\":" + added + "}"; this.lastError = null; this.totalManaged += managed; }
    public void fail(String error) { this.lastRunAt = Instant.now(); this.lastError = error; }
}
