package com.daon.daonpay.domain.disasteralert.service;

import com.daon.daonpay.domain.automation.entity.AutomationLog;
import com.daon.daonpay.domain.automation.repository.AutomationLogRepository;
import com.daon.daonpay.domain.disasteralert.entity.DisasterAlert;
import com.daon.daonpay.domain.disasteralert.repository.DisasterAlertRepository;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

/** Configured public emergency-alert feed를 수집한다. 원본 URL·키는 환경 설정으로만 주입한다. */
@Service @RequiredArgsConstructor
public class DisasterAlertCollectionService {
    private final DisasterAlertRepository alertRepository; private final AutomationLogRepository logRepository; private final RestClient.Builder restClientBuilder;
    @Value("${daonpay.disasters.feed-url:}") private String feedUrl;

    @Scheduled(fixedDelayString="${daonpay.disasters.delay-ms:300000}") public void scheduledCollect(){ collect("SCHEDULE"); }
    @Transactional public int collectNow(){ return collect("MANUAL"); }
    @Transactional public int collect(String trigger) {
        if(feedUrl.isBlank()){ logRepository.save(new AutomationLog("DISASTERS",trigger,0,0,"재난문자 feed-url이 설정되지 않았습니다.")); return 0; }
        try {
            Object response=restClientBuilder.build().get().uri(feedUrl).retrieve().body(Object.class);
            List<Map<String,Object>> rows=rowsOf(response); int added=0;
            for(Map<String,Object> row:rows){ String region=text(row,"region","location","area"); String message=text(row,"message","msg","content"); if(region.isBlank()||message.isBlank()) continue;
                alertRepository.save(new DisasterAlert(region,text(row,"type","disasterType").isBlank()?"재난":text(row,"type","disasterType"),text(row,"level","category").isBlank()?"긴급재난":text(row,"level","category"),message,0)); added++; }
            logRepository.save(new AutomationLog("DISASTERS",trigger,added,0,"재난문자 "+added+"건 수집")); return added;
        } catch(Exception e){ String msg=e.getMessage()==null?e.getClass().getSimpleName():e.getMessage(); logRepository.save(new AutomationLog("DISASTERS",trigger,0,1,msg.substring(0,Math.min(1000,msg.length())))); return 0; }
    }
    @SuppressWarnings("unchecked") private static List<Map<String,Object>> rowsOf(Object value){ if(value instanceof List<?> list) return list.stream().filter(Map.class::isInstance).map(v->(Map<String,Object>)v).toList(); if(value instanceof Map<?,?> map){ Object rows=map.get("items"); if(rows==null) rows=map.get("content"); if(rows==null) rows=map.get("data"); return rowsOf(rows); } return List.of(); }
    private static String text(Map<String,Object> row,String... keys){ for(String key:keys){Object v=row.get(key);if(v!=null&&!String.valueOf(v).isBlank())return String.valueOf(v).trim();}return ""; }
}
