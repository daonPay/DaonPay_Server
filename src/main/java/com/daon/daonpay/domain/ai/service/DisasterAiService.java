package com.daon.daonpay.domain.ai.service;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.global.exception.CustomException;
import com.daon.daonpay.global.exception.ErrorCode;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Year;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class DisasterAiService {

    private final RestClient.Builder restClientBuilder;
    private final DisasterNotificationService notificationService;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Value("${daonpay.ai.base-url:http://127.0.0.1:8000}")
    private String aiBaseUrl;

    /** 본선 시연용: 예시 사진으로 분석하면 위험도 HIGH로 처리해 재난 알림까지 보낸다. 운영에서는 false로 끈다. */
    @Value("${daonpay.ai.demo-sample-enabled:true}")
    private boolean demoSampleEnabled;

    private static final String DEMO_SAMPLE_MESSAGE = "산불 피해 위험이 높아요. 가까운 대피소와 안전 정보를 확인해 주세요.";

    /** Clients call Spring only; the Python model stays a private local service. */
    public JsonNode analyze(DamageAnalysisRequest request) {
        Map<String, Object> body = jsonBody(request);

        return restClientBuilder.baseUrl(aiBaseUrl).build()
                .post()
                .uri("/api/damage/analyze")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
    }

    /** Forward optional evidence photos and the same questionnaire to FastAPI. */
    public JsonNode analyzeRisk(DamageAnalysisRequest request, MultipartFile[] photos) {
        return analyzeRisk(request, photos, false, null);
    }

    /**
     * demoSample이 true이고 시연 모드가 켜져 있으면, 모델 결과를 HIGH·알림 권고로 바꾸고
     * demo_sample=true를 응답에 남긴다. 리허설 직후 본 시연에서도 알림이 가도록 1시간 중복 제한은 건너뛴다.
     */
    public JsonNode analyzeRisk(DamageAnalysisRequest request, MultipartFile[] photos, boolean demoSample) {
        return analyzeRisk(request, photos, demoSample, null);
    }

    /**
     * 시연용 예시 분석은 실행한 로그인 사용자에게도 직접 알림을 남긴다. 따라서
     * 프로필에 저장된 지역 표기가 요청 지역과 달라도 시연 결과를 바로 확인할 수 있다.
     */
    public JsonNode analyzeRisk(DamageAnalysisRequest request, MultipartFile[] photos, boolean demoSample,
                                Long requestingUserId) {
        long startedAt = System.nanoTime();
        validateSatellitePhotos(photos);
        int photoCount = photos.length;
        log.info("satellite risk analysis started: region={}, district={}, photos={}",
                request.region(), request.district(), photoCount);
        MultipartPayload payload = multipartPayload(request, photos);
        JsonNode result = sendRiskPayload(payload);
        if (result == null) {
            throw new IllegalStateException("위성사진 위험 분석 결과가 비어 있습니다.");
        }

        boolean demo = demoSample && demoSampleEnabled && result instanceof ObjectNode;
        if (demo) {
            ObjectNode objectNode = (ObjectNode) result;
            objectNode.put("model_risk_level", result.path("risk_level").asText(""));
            objectNode.put("risk_level", "HIGH");
            objectNode.put("notification_recommended", true);
            objectNode.put("message", DEMO_SAMPLE_MESSAGE);
            objectNode.put("demo_sample", true);
        }

        int notificationsCreated = notificationService.createForRiskResult(
                result, request, demo, demo ? requestingUserId : null);
        if (result instanceof ObjectNode objectNode) {
            objectNode.put("notifications_created", notificationsCreated);
        }
        log.info("satellite risk analysis completed: region={}, riskLevel={}, notificationsCreated={}, elapsedMs={}",
                request.region(), result.path("risk_level").asText(), notificationsCreated,
                (System.nanoTime() - startedAt) / 1_000_000);
        return result;
    }

    /**
     * 이 API의 목적은 전·후 위성사진 비교다. 한 장 이하 또는 세 장 이상을 조용히
     * 받아들이면 비교 순서와 판단 근거가 모호해지므로 정확히 두 장만 허용한다.
     */
    private static void validateSatellitePhotos(MultipartFile[] photos) {
        if (photos == null || photos.length != 2
                || photos[0] == null || photos[1] == null
                || photos[0].isEmpty() || photos[1].isEmpty()) {
            throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }

    private JsonNode sendRiskPayload(MultipartPayload payload) {
        try {
            HttpURLConnection connection = (HttpURLConnection) URI.create(aiBaseUrl + "/api/risk/analyze")
                    .toURL().openConnection();
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + payload.boundary());
            connection.setFixedLengthStreamingMode(payload.body().length);
            connection.getOutputStream().write(payload.body());

            int status = connection.getResponseCode();
            try (InputStream response = status < 400 ? connection.getInputStream() : connection.getErrorStream()) {
                String detail = response == null ? "" : new String(response.readAllBytes(), StandardCharsets.UTF_8);
                if (status >= 400) {
                    throw new IllegalStateException("AI 모델 응답 오류 (" + status + "): " + detail);
                }
                return OBJECT_MAPPER.readTree(detail);
            }
        } catch (IOException error) {
            throw new IllegalStateException("AI 모델로 위성사진을 전송할 수 없습니다.", error);
        }
    }

    /**
     * Build the wire format ourselves. Spring's multipart converters omitted the
     * file parts when this RestClient forwarded servlet MultipartFile instances.
     */
    private static MultipartPayload multipartPayload(DamageAnalysisRequest request, MultipartFile[] photos) {
        String boundary = "DaonPay-" + UUID.randomUUID();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        jsonBody(request).forEach((name, value) -> writeTextPart(output, boundary, name, String.valueOf(value)));
        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (photo != null && !photo.isEmpty()) {
                    writeFilePart(output, boundary, photo);
                }
            }
        }
        write(output, "--" + boundary + "--\r\n");
        return new MultipartPayload(boundary, output.toByteArray());
    }

    private static void writeTextPart(ByteArrayOutputStream output, String boundary, String name, String value) {
        write(output, "--" + boundary + "\r\n");
        write(output, "Content-Disposition: form-data; name=\"" + name + "\"\r\n\r\n");
        write(output, value + "\r\n");
    }

    private static void writeFilePart(ByteArrayOutputStream output, String boundary, MultipartFile photo) {
        try {
            write(output, "--" + boundary + "\r\n");
            write(output, "Content-Disposition: form-data; name=\"photos\"; filename=\""
                    + filenameOf(photo) + "\"\r\n");
            write(output, "Content-Type: " + mediaTypeOf(photo) + "\r\n\r\n");
            output.write(photo.getBytes());
            write(output, "\r\n");
        } catch (IOException error) {
            throw new IllegalStateException("위성사진 파일을 읽을 수 없습니다.", error);
        }
    }

    private static String filenameOf(MultipartFile photo) {
        String filename = photo.getOriginalFilename();
        return filename == null || filename.isBlank() ? "satellite-image"
                : filename.replace("\r", "").replace("\n", "").replace("\"", "");
    }

    private static MediaType mediaTypeOf(MultipartFile photo) {
        String contentType = photo.getContentType();
        return contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType);
    }

    private static void write(ByteArrayOutputStream output, String value) {
        output.writeBytes(value.getBytes(StandardCharsets.UTF_8));
    }

    private record MultipartPayload(String boundary, byte[] body) {
    }

    private static Map<String, Object> jsonBody(DamageAnalysisRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        // The deployed XGBoost model was trained with these nationwide damage fields.
        // The client questionnaire intentionally stays unchanged; values unavailable in it
        // are sent as neutral defaults rather than pretending to know casualty data.
        body.put("year", Year.now().getValue());
        body.put("disaster_type", request.disasterType());
        body.put("region", request.region());
        body.put("district", blankToDefault(request.district(), "미상"));
        body.put("damage_amount", valueOrDefault(request.estimatedDamageAmount(), 0));
        body.put("recovery_cost", 0);
        body.put("deaths", 0);
        body.put("injuries", 0);
        body.put("displaced_people", request.homeUninhabitable()
                ? (request.householdSize() == null ? 1 : request.householdSize())
                : 0);
        body.put("damaged_buildings", request.homeUninhabitable() ? 1 : 0);
        body.put("damaged_facilities", 0);

        return body;
    }

    private static String blankToDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static double valueOrDefault(Double value, double defaultValue) {
        return value == null ? defaultValue : value;
    }
}
