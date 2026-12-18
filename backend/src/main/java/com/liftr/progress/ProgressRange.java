package com.liftr.progress;

/** Chart windows: last 7 days, 30 days, 90 days, or everything. */
public enum ProgressRange {
    WEEK(7), MONTH(30), QUARTER(90), ALL(0);

    private final int days;

    ProgressRange(int days) {
        this.days = days;
    }

    public int days() {
        return days;
    }
}
