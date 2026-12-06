package com.daon.daonpay.domain.ai.config;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.ai.service.DisasterAiService;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * 시연용 자동 위성 변화 감지 작업.
 *
 * <p>실제 위성 제공사 연동 전에는 검증된 전·후 샘플 이미지를 주기적으로 비교한다. 기능을
 * 명시적으로 켠 환경에서만 실행하므로 일반 운영 환경에서 임의의 알림을 생성하지 않는다.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "daonpay.demo.satellite", name = "enabled", havingValue = "true")
public class DemoSatelliteAutoAnalysisScheduler {

    private static final String BEFORE_IMAGE = "demo-satellite/before.ppm";
    private static final String AFTER_IMAGE = "demo-satellite/after.ppm";

    private final DisasterAiService disasterAiService;

    @Value("${daonpay.demo.satellite.region:서울}")
    private String region;

    @Value("${daonpay.demo.satellite.district:시연지역}")
    private String district;

    @Scheduled(
            initialDelayString = "${daonpay.demo.satellite.initial-delay-ms:15000}",
            fixedDelayString = "${daonpay.demo.satellite.interval-ms:120000}"
    )
    public void analyzePreparedSatellitePair() {
        try {
            var result = disasterAiService.analyzeRisk(
                    new DamageAnalysisRequest(
                            "홍수", region, district, 0.0, 0.0,
                            false, false, null, false, false,
                            "시연용 자동 위성 변화 감지"
                    ),
                    new MultipartFile[] {sample(BEFORE_IMAGE, "before.ppm"), sample(AFTER_IMAGE, "after.ppm")}
            );
            log.info("자동 위성 시연 분석 완료: region={}, district={}, riskLevel={}, notificationsCreated={}",
                    region, district, result.path("risk_level").asText(),
                    result.path("notifications_created").asInt());
        } catch (Exception error) {
            // 주기 작업 한 번의 실패가 서버 전체를 중단시키지 않도록 다음 주기에 재시도한다.
            log.error("자동 위성 시연 분석에 실패했습니다.", error);
        }
    }

    private static MultipartFile sample(String resourcePath, String filename) throws IOException {
        ClassPathResource resource = new ClassPathResource(resourcePath);
        return new InMemoryMultipartFile(filename, resource.getInputStream().readAllBytes());
    }

    private record InMemoryMultipartFile(String filename, byte[] bytes) implements MultipartFile {

        @Override
        public String getName() {
            return "photos";
        }

        @Override
        public String getOriginalFilename() {
            return filename;
        }

        @Override
        public String getContentType() {
            return "image/x-portable-pixmap";
        }

        @Override
        public boolean isEmpty() {
            return bytes.length == 0;
        }

        @Override
        public long getSize() {
            return bytes.length;
        }

        @Override
        public byte[] getBytes() {
            return bytes.clone();
        }

        @Override
        public InputStream getInputStream() {
            return new ByteArrayInputStream(bytes);
        }

        @Override
        public void transferTo(File destination) throws IOException {
            Files.write(destination.toPath(), bytes);
        }

        @Override
        public void transferTo(Path destination) throws IOException {
            Files.write(destination, bytes);
        }
    }
}
