package com.daon.daonpay.domain.user.dto.response;

import com.daon.daonpay.domain.user.entity.IncomeBracket;
import com.daon.daonpay.domain.user.entity.User;
import java.util.List;

/** 월 소득 기준의 1차 안내이며 실제 수급 여부를 확정하지 않는다. */
public record IncomeAssessmentResponse(
        boolean profileComplete, Integer householdSize, Long monthlyIncome, IncomeBracket incomeBracket,
        String bracketLabel, String medianIncomeGuide, boolean basicLivelihoodIncomePotential,
        boolean emergencyWelfareIncomePotential, boolean temporaryDisasterSupportIncomePotential,
        List<String> guidance) {
    public static IncomeAssessmentResponse from(User user) {
        if (user.getHouseholdSize() == null || user.getMonthlyIncome() == null || user.getIncomeBracket() == null) {
            return new IncomeAssessmentResponse(false, user.getHouseholdSize(), user.getMonthlyIncome(), null, null, null,
                    false, false, false, List.of("가구원 수와 월 소득을 입력하면 지원금 소득 기준을 안내해 드려요."));
        }
        IncomeBracket bracket = user.getIncomeBracket();
        boolean basic = bracket == IncomeBracket.LOW;
        boolean emergency = bracket.isAtMost(IncomeBracket.LOWER_MIDDLE);
        boolean temporary = bracket.isAtMost(IncomeBracket.UPPER_MIDDLE);
        String label = switch (bracket) { case LOW -> "저소득"; case LOWER_MIDDLE -> "중저소득"; case MIDDLE -> "중간소득"; case UPPER_MIDDLE -> "중상소득"; case HIGH -> "고소득"; };
        String guide = switch (bracket) { case LOW -> "기준 중위소득 50% 이하 추정"; case LOWER_MIDDLE -> "기준 중위소득 50% 초과~75% 이하 추정"; case MIDDLE -> "기준 중위소득 75% 초과~100% 이하 추정"; case UPPER_MIDDLE -> "기준 중위소득 100% 초과~150% 이하 추정"; case HIGH -> "기준 중위소득 150% 초과 추정"; };
        List<String> guidance = temporary
                ? List.of("한시적 재난·민생지원금의 소득 기준을 충족할 가능성이 있어요.", "재산·금융재산·건강보험료와 해당 사업 공고를 함께 확인해 주세요.")
                : List.of("소득 선별형 지원의 기준을 충족할 가능성이 낮아요.", "특별재난지역 보편 지급이나 지자체 사업은 소득과 무관할 수 있어요.");
        return new IncomeAssessmentResponse(true, user.getHouseholdSize(), user.getMonthlyIncome(), bracket, label, guide,
                basic, emergency, temporary, guidance);
    }
}
