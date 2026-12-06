package com.daon.daonpay.domain.areagrant.service;

import com.daon.daonpay.domain.areagrant.entity.AreaGrant;
import com.daon.daonpay.domain.areagrant.entity.AreaGrantPayment;
import com.daon.daonpay.domain.areagrant.repository.AreaGrantPaymentRepository;
import com.daon.daonpay.domain.notification.service.DisasterNotificationService;
import com.daon.daonpay.domain.supportfund.service.SupportFundService;
import com.daon.daonpay.domain.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** 대상 한 명의 지급 단위. 실패해도 호출자가 다음 대상을 계속 처리할 수 있도록 독립 트랜잭션을 사용한다. */
@Service
@RequiredArgsConstructor
public class AreaGrantPayoutService {
    private final AreaGrantPaymentRepository paymentRepository;
    private final SupportFundService supportFundService;
    private final DisasterNotificationService notificationService;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean payOne(AreaGrant grant, User user) {
        if (paymentRepository.existsByAreaGrantIdAndUserId(grant.getId(), user.getId())) return false;
        supportFundService.grant(user.getId(), grant.getAmountPerPerson());
        notificationService.createGrantReceived(user.getId(), grant.getAmountPerPerson());
        paymentRepository.save(new AreaGrantPayment(grant.getId(), user.getId(), grant.getAmountPerPerson()));
        return true;
    }
}
