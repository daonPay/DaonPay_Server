package com.daon.daonpay.domain.ai.service;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DisasterAiService {

    private final RestClient.Builder restClientBuilder;

    @Value("${daonpay.ai.base-url:http://127.0.0.1:8000}")
    private String aiBaseUrl;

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
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        jsonBody(request).forEach((key, value) -> body.add(key, value));
        if (photos != null) {
            for (MultipartFile photo : photos) {
                if (photo != null && !photo.isEmpty()) {
                    body.add("photos", photo.getResource());
                }
            }
        }
        return restClientBuilder.baseUrl(aiBaseUrl).build()
                .post()
                .uri("/api/risk/analyze")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
    }

    private static Map<String, Object> jsonBody(DamageAnalysisRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("disaster_type", request.disasterType());
        body.put("region", request.region());
        body.put("district", blankToDefault(request.district(), "미상"));
        body.put("flood_height_cm", valueOrDefault(request.floodHeightCm(), 0));
        body.put("estimated_damage_amount", valueOrDefault(request.estimatedDamageAmount(), 0));
        body.put("is_home_uninhabitable", request.homeUninhabitable());
        body.put("is_urgent_evacuation", request.urgentEvacuation());
        body.put("household_size", request.householdSize() == null ? 1 : request.householdSize());
        body.put("income_eligible", request.incomeEligible());
        body.put("duplicate_support", request.duplicateSupport());
        body.put("report_text", blankToDefault(request.reportText(), ""));

        return body;
    }

    private static String blankToDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static double valueOrDefault(Double value, double defaultValue) {
        return value == null ? defaultValue : value;
    }
}
