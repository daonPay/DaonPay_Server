package com.daon.daonpay.domain.notification.entity;

/**
 * 사용자 알림함에 표시하는 이벤트 종류.
 *
 * <p>시연에서 사용하는 지원금 수령·QR 결제 외에도, 재난 및 지원사업 관련 알림을
 * 같은 API 형식으로 확장할 수 있도록 둔다.</p>
 */
public enum NotificationType {
    GRANT_RECEIVED,
    PAYMENT_DONE,
    GRANT_EXPIRING,
    DISASTER_ALERT,
    NEW_BENEFIT
}
