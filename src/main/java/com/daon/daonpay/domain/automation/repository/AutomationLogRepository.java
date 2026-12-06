package com.daon.daonpay.domain.automation.repository;
import com.daon.daonpay.domain.automation.entity.AutomationLog;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable; import org.springframework.data.jpa.repository.JpaRepository;
public interface AutomationLogRepository extends JpaRepository<AutomationLog, Long> { Page<AutomationLog> findAllByJobOrderByRunAtDesc(String job, Pageable pageable); }
