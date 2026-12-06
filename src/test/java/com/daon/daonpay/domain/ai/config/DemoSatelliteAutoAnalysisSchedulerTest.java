package com.daon.daonpay.domain.ai.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.daon.daonpay.domain.ai.dto.request.DamageAnalysisRequest;
import com.daon.daonpay.domain.ai.service.DisasterAiService;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

@ExtendWith(MockitoExtension.class)
class DemoSatelliteAutoAnalysisSchedulerTest {

    @Mock
    private DisasterAiService disasterAiService;

    @InjectMocks
    private DemoSatelliteAutoAnalysisScheduler scheduler;

    @Test
    void periodicallyForwardsPreparedBeforeAndAfterSatellitePhotosWithoutClientRequest() throws Exception {
        var result = JsonNodeFactory.instance.objectNode()
                .put("risk_level", "HIGH")
                .put("notifications_created", 1);
        when(disasterAiService.analyzeRisk(any(), any())).thenReturn(result);
        ReflectionTestUtils.setField(scheduler, "region", "서울");
        ReflectionTestUtils.setField(scheduler, "district", "시연지역");

        scheduler.analyzePreparedSatellitePair();

        var request = ArgumentCaptor.forClass(DamageAnalysisRequest.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<MultipartFile[]> photos = ArgumentCaptor.forClass(MultipartFile[].class);
        verify(disasterAiService).analyzeRisk(request.capture(), photos.capture());
        assertThat(request.getValue().region()).isEqualTo("서울");
        assertThat(request.getValue().district()).isEqualTo("시연지역");
        assertThat(photos.getValue())
                .hasSize(2)
                .allSatisfy(photo -> assertThat(photo.getSize()).isPositive());
        assertThat(photos.getValue()[0].getOriginalFilename()).isEqualTo("before.ppm");
        assertThat(photos.getValue()[1].getOriginalFilename()).isEqualTo("after.ppm");
    }
}
