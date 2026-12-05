package com.daon.daonpay.domain.user.entity;

/**
 * 지원사업 자격 판단에 사용할 선택형 사용자 정보.
 * 기존 계정과의 호환을 위해 null(미입력)도 허용한다.
 */
public enum Gender {
    FEMALE,
    MALE,
    OTHER,
    UNDISCLOSED
}
