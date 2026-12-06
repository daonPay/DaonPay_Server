package com.daon.daonpay.domain.notification.controller;

import com.daon.daonpay.domain.notification.dto.response.DisasterNotificationResponse;
import com.daon.daonpay.domain.notification.dto.response.NotificationReadAllResponse;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.global.jwt.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class DisasterNotificationController {
    private final DisasterNotificationService notificationService;

    @GetMapping("/me")
    public Page<DisasterNotificationResponse> findMine(
            @AuthenticationPrincipal AuthUser authUser,
            @RequestParam(name = "isRead", required = false) Boolean isRead,
            @PageableDefault(size = 6) Pageable pageable) {
        return notificationService.findMine(authUser.userId(), isRead, pageable);
    }

    @PatchMapping("/{notificationId}/read")
    public void markRead(@AuthenticationPrincipal AuthUser authUser, @PathVariable Long notificationId) {
        notificationService.markRead(authUser.userId(), notificationId);
    }

    @PatchMapping("/read-all")
    public NotificationReadAllResponse markAllRead(@AuthenticationPrincipal AuthUser authUser) {
        return notificationService.markAllRead(authUser.userId());
    }
}
