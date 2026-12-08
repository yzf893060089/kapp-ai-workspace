package com.kapp.trade.domain.enums;

public enum PeriodType {
    MONTHLY(30),
    QUARTERLY(90),
    YEARLY(365);

    private final int defaultDays;

    PeriodType(int defaultDays) {
        this.defaultDays = defaultDays;
    }

    public int getDefaultDays() {
        return defaultDays;
    }
}
