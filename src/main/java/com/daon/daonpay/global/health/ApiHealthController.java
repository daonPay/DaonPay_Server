package com.daon.daonpay.global.health;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 배포 직후 애플리케이션이 HTTP 요청을 처리할 수 있는지 확인하는 경량 상태 확인 API.
 * 외부 의존성의 상세 정보는 노출하지 않는다.
 */
@RestController
@RequestMapping("/api/health")
public class ApiHealthController {

    @GetMapping
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
