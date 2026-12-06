package com.daon.daonpay.domain.automation.service;

import com.daon.daonpay.domain.areagrant.dto.response.AreaGrantResponse;
import com.daon.daonpay.domain.areagrant.service.AreaGrantService;
import com.daon.daonpay.domain.automation.dto.request.AutomationUpdateRequest;
import com.daon.daonpay.domain.automation.dto.response.*;
import com.daon.daonpay.domain.automation.entity.*;
import com.daon.daonpay.domain.automation.repository.*;
import com.daon.daonpay.domain.disasteralert.entity.DisasterAlert;
import com.daon.daonpay.domain.disasteralert.repository.DisasterAlertRepository;
import com.daon.daonpay.domain.notification.entity.RiskLevel;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.global.exception.*;
import java.time.Instant; import java.time.LocalDate; import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

@Service @RequiredArgsConstructor
public class AutomationService {
    private static final String SATELLITE = "SATELLITE";
    private final AutomationJobRepository jobRepository; private final AutomationLogRepository logRepository;
    private final AreaGrantService areaGrantService; private final DisasterNotificationService notificationService;
    private final DisasterAlertRepository alertRepository; private final RestClient.Builder restClientBuilder;
    @Value("${daonpay.ai.base-url:http://127.0.0.1:8000}") private String aiBaseUrl;
    /** 시연 기본값: 외부 지도/주소 API 없이 준비된 위성 샘플을 사용한다. */
    @Value("${daonpay.automation.satellite.demo-mode:true}") private boolean demoMode;

    @Transactional public List<AutomationJobResponse> list() { return List.of(AutomationJobResponse.from(getSatellite(SATELLITE))); }
    @Transactional public AutomationJobResponse update(String job, AutomationUpdateRequest request) { AutomationJob j=getSatellite(job); String regions=request.regions()==null?null:"[\""+String.join("\",\"",request.regions().stream().map(String::trim).toList())+"\"]"; j.update(request.enabled(),regions,request.autoApply(),request.amountPerPerson(),request.minRiskLevel()); return AutomationJobResponse.from(j); }
    @Transactional(readOnly=true) public Page<AutomationLogResponse> logs(String job, Pageable p){ verifySatellite(job); return logRepository.findAllByJobOrderByRunAtDesc(job,p).map(AutomationLogResponse::from); }
    @Transactional public AutomationJobResponse runNow(String job) { verifySatellite(job); execute("MANUAL"); return response(); }
    @Scheduled(fixedDelayString="${daonpay.automation.satellite.delay-ms:120000}") @Transactional public void scheduledRun(){ if(jobRepository.findById(SATELLITE).map(AutomationJob::isEnabled).orElse(true)) execute("SCHEDULE"); }

    @Transactional public void execute(String trigger) {
        AutomationJob job=getSatellite(SATELLITE); if(!job.isEnabled()) return;
        int added=0, failed=0; long managed=0; String message="감지할 지역이 없습니다.";
        try {
            for(String configuredRegion: job.getRegions().replaceAll("[\\[\\]\"]", "").split(",")) { if(configuredRegion.isBlank()) continue;
                RegionTarget target=RegionTarget.parse(configuredRegion.trim());
                String level=analyzeRiskLevel(target);
                if(riskRank(level)<riskRank(job.getMinRiskLevel())) { message=target.region+" "+target.district+" 위험도가 기준보다 낮습니다."; continue; }
                String region=target.region; String district=target.district;
                AreaGrantResponse grant=areaGrantService.createSatellite(region.trim(),district,"WILDFIRE",level,job.getAmountPerPerson(),job.isAutoApply(),Instant.now());
                if(grant!=null){ added++; managed += grant.targetCount(); notificationService.createSatelliteRiskAlert(region.trim(),district,RiskLevel.valueOf(level),"위성에서 위험 변화가 감지되었습니다. 안전 정보를 확인해 주세요."); alertRepository.save(new DisasterAlert(region.trim()+" "+district,"산불","긴급재난","위성 분석에서 "+level+" 위험이 감지되었습니다.",1)); message=region.trim()+" "+district+" 위험도 "+level+" → "+(job.isAutoApply()?"즉시 지급":"지급 대기")+" 1건"; }
            }
            job.complete(added, managed);
        } catch(Exception e) { failed=1; message="위성 분석 실행 실패"; job.fail(safeMessage(e)); }
        logRepository.save(new AutomationLog(SATELLITE,trigger,added,failed,message));
    }
    private AutomationJob getSatellite(String job){ verifySatellite(job); return jobRepository.findById(SATELLITE).orElseGet(()->jobRepository.save(new AutomationJob(SATELLITE))); }
    private void verifySatellite(String job){ if(!SATELLITE.equals(job)) throw new CustomException(ErrorCode.RESOURCE_NOT_FOUND); }
    private AutomationJobResponse response(){ return jobRepository.findById(SATELLITE).map(AutomationJobResponse::from).orElseThrow(); }
    private static int riskRank(String s){ return "HIGH".equals(s)?2:"MEDIUM".equals(s)?1:0; }
    private String analyzeRiskLevel(RegionTarget target) {
        try {
            Map<String,Object> result;
            if (demoMode) result=restClientBuilder.baseUrl(aiBaseUrl).build().post().uri("/api/satellite/burn/sample-analyze")
                    .body(Map.of("sample_id","california-fire-demo")).retrieve().body(Map.class);
            else result=restClientBuilder.baseUrl(aiBaseUrl).build().post().uri("/api/satellite/burn/auto-analyze")
                    .body(Map.of("address",target.region+" "+target.district,"disaster_date",LocalDate.now().minusDays(100).toString())).retrieve().body(Map.class);
            return String.valueOf(result.getOrDefault(demoMode ? "severity" : "satellite_preliminary_damage_grade", "LOW"));
        } catch (Exception e) {
            if (!demoMode) throw e;
            // 시연은 외부 모델 서버가 아직 켜지지 않아도 끊기지 않게, 명시된 데모 위험 신호를 사용한다.
            return "HIGH";
        }
    }
    private record RegionTarget(String region,String district) { static RegionTarget parse(String value) { int separator=value.lastIndexOf(' '); if(separator<1 || separator==value.length()-1) throw new CustomException(ErrorCode.INVALID_INPUT_VALUE); return new RegionTarget(value.substring(0,separator).trim(),value.substring(separator+1).trim()); } }
    private static String safeMessage(Exception e){String s=e.getMessage();return s==null?e.getClass().getSimpleName():s.substring(0,Math.min(s.length(),1000));}
}
