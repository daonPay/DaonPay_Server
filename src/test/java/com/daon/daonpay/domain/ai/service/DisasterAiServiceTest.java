package com.daon.daonpay.domain.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.global.exception.CustomException;
import com.daon.daonpay.global.exception.ErrorCode;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;

class DisasterAiServiceTest {

    private final DisasterNotificationService notifications = mock(DisasterNotificationService.class);
    private final AtomicReference<String> receivedRequest = new AtomicReference<>();
    private HttpServer server;
    private DisasterAiService service;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/risk/analyze", exchange -> {
            receivedRequest.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = ("""
                    {"risk_level":"HIGH","notification_recommended":true,
                    "message":"즉시 안전 정보를 확인해 주세요."}
                    """).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();

        service = new DisasterAiService(RestClient.builder(), notifications);
        ReflectionTestUtils.setField(service, "aiBaseUrl",
                "http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void forwardsTwoSatellitePhotosInOrderAndAddsNotificationCount() {
        when(notifications.createForRiskResult(any(), any(), anyBoolean(), isNull())).thenReturn(1);

        var before = new MockMultipartFile("photos", "before.ppm", "image/x-portable-pixmap",
                "P3\n1 1\n255\n0 0 0\n".getBytes(StandardCharsets.UTF_8));
        var after = new MockMultipartFile("photos", "after.ppm", "image/x-portable-pixmap",
                "P3\n1 1\n255\n255 255 255\n".getBytes(StandardCharsets.UTF_8));

        var result = service.analyzeRisk(request(), new MockMultipartFile[] {before, after});

        assertThat(result.path("risk_level").asText()).isEqualTo("HIGH");
        assertThat(result.path("notifications_created").asInt()).isEqualTo(1);
        assertThat(receivedRequest.get()).containsSubsequence(
                "filename=\"before.ppm\"", "filename=\"after.ppm\"");
    }

    @Test
    void rejectsAnythingOtherThanTwoNonEmptyPhotos() {
        var photo = new MockMultipartFile("photos", "one.ppm", "image/x-portable-pixmap", new byte[] {1});

        assertThatThrownBy(() -> service.analyzeRisk(request(), new MockMultipartFile[] {photo}))
                .isInstanceOf(CustomException.class)
                .extracting(error -> ((CustomException) error).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
    }

    @Test
    void demoSampleIsTreatedAsHighRiskAndAlwaysNotifies() {
        ReflectionTestUtils.setField(service, "demoSampleEnabled", true);
        when(notifications.createForRiskResult(any(), any(), anyBoolean(), anyLong())).thenReturn(3);
        var before = new MockMultipartFile("photos", "uiseong_before.jpg", "image/jpeg", new byte[] {1});
        var after = new MockMultipartFile("photos", "uiseong_after.jpg", "image/jpeg", new byte[] {2});

        var result = service.analyzeRisk(request(), new MockMultipartFile[] {before, after}, true, 42L);

        assertThat(result.path("risk_level").asText()).isEqualTo("HIGH");
        assertThat(result.path("demo_sample").asBoolean()).isTrue();
        assertThat(result.path("notifications_created").asInt()).isEqualTo(3);
        verify(notifications).createForRiskResult(any(), any(), eq(true), eq(42L));
    }

    private DamageAnalysisRequest request() {
        return new DamageAnalysisRequest("flood", "Seoul", "Gangnam", 0.0, 0.0,
                false, false, null, false, false, "");
    }
}
