package com.daon.daonpay.domain.automation.dto.response;
import com.daon.daonpay.domain.automation.entity.AutomationLog; import java.time.Instant;
public record AutomationLogResponse(Long logId, Instant runAt, String trigger, int added, int failed, String message) { public static AutomationLogResponse from(AutomationLog l) { return new AutomationLogResponse(l.getId(),l.getRunAt(),l.getTrigger(),l.getAdded(),l.getFailed(),l.getMessage()); } }
