package com.daon.daonpay.domain.automation.entity;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity @Table(name = "automation_logs", indexes = @Index(name = "idx_automation_logs_job_run", columnList = "job,run_at"))
@Getter @NoArgsConstructor
public class AutomationLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, length = 30) private String job;
    @Column(name = "run_at", nullable = false) private Instant runAt;
    // MariaDB 예약어인 trigger를 컬럼명으로 사용하면 테이블 생성과 INSERT가 실패해요.
    @Column(name = "trigger_type", nullable = false, length = 12) private String trigger;
    @Column(nullable = false) private int added;
    @Column(nullable = false) private int failed;
    @Column(nullable = false, length = 1000) private String message;
    public AutomationLog(String job, String trigger, int added, int failed, String message) { this.job=job; this.trigger=trigger; this.added=added; this.failed=failed; this.message=message; this.runAt=Instant.now(); }
}
