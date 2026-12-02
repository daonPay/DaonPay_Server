package com.daon.daonpay.domain.user.entity;
public enum IncomeBracket { LOW, LOWER_MIDDLE, MIDDLE, UPPER_MIDDLE, HIGH;
    public boolean isAtMost(IncomeBracket limit) { return ordinal() <= limit.ordinal(); } }
