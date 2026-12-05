package com.daon.daonpay.domain.notification.controller;

import com.daon.daonpay.domain.notification.dto.response.DisasterNotificationResponse;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.global.jwt.AuthUser;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class DisasterNotificationController {
    private final DisasterNotificationService notificationService;

    @GetMapping("/me")
    public List<DisasterNotificationResponse> findMine(@AuthenticationPrincipal AuthUser authUser) {
        return notificationService.findMine(authUser.userId());
    }

    @PatchMapping("/{notificationId}/read")
    public void markRead(@AuthenticationPrincipal AuthUser authUser, @PathVariable Long notificationId) {
        notificationService.markRead(authUser.userId(), notificationId);
    }
}
