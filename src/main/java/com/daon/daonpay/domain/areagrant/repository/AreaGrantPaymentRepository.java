package com.daon.daonpay.domain.areagrant.repository;

import com.daon.daonpay.domain.areagrant.entity.AreaGrantPayment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AreaGrantPaymentRepository extends JpaRepository<AreaGrantPayment, Long> {
    boolean existsByAreaGrantIdAndUserId(Long areaGrantId, Long userId);
}
