package com.daon.daonpay.domain.notification.repository;

import com.daon.daonpay.domain.notification.entity.DisasterNotification;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DisasterNotificationRepository extends JpaRepository<DisasterNotification, Long> {
    List<DisasterNotification> findAllByUserIdOrderByCreatedAtDesc(Long userId);
}
