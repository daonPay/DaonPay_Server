package com.daon.daonpay.domain.user.entity;

public enum IncomeBracket {
    LOW, LOWER_MIDDLE, MIDDLE, UPPER_MIDDLE, HIGH;

    private static final long[] MEDIAN_INCOMES_2026 = {
            2_564_238L, 4_199_292L, 5_359_036L, 6_494_738L,
            7_556_719L, 8_555_952L, 9_515_150L,
    };

    public boolean isAtMost(IncomeBracket limit) {
        return ordinal() <= limit.ordinal();
    }

    public static IncomeBracket fromMonthlyIncome(long monthlyIncome, int householdSize) {
        long[] limits = monthlyLimits(householdSize);
        if (monthlyIncome <= limits[0]) return LOW;
        if (monthlyIncome <= limits[1]) return LOWER_MIDDLE;
        if (monthlyIncome <= limits[2]) return MIDDLE;
        if (monthlyIncome <= limits[3]) return UPPER_MIDDLE;
        return HIGH;
    }

    public static long[] monthlyLimits(int householdSize) {
        if (householdSize < 1 || householdSize > MEDIAN_INCOMES_2026.length) {
            throw new IllegalArgumentException("가구원 수는 1~7명만 지원합니다.");
        }
        long median = MEDIAN_INCOMES_2026[householdSize - 1];
        return new long[] {median / 2, median * 75 / 100, median, median * 150 / 100};
    }
}
