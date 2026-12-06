package com.daon.daonpay.domain.user.dto.response;

import com.daon.daonpay.domain.user.entity.IncomeBracket;
import com.daon.daonpay.domain.user.entity.Role;
import com.daon.daonpay.domain.user.entity.User;

public record UserProfileResponse(
        Long userId, String email, String name, Role role,
        Integer age, String region, String district, IncomeBracket incomeBracket,
        Long monthlyIncome, Integer householdSize,
        String gender, Boolean householdHead, Integer childrenCount) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(user.getId(), user.getEmail(), user.getName(), user.getRole(),
                user.getAge(), user.getRegion(), user.getDistrict(), user.getIncomeBracket(),
                user.getMonthlyIncome(), user.getHouseholdSize(),
                user.getGender(), user.getHouseholdHead(), user.getChildrenCount());
    }
}
