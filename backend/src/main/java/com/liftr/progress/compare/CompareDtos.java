package com.liftr.progress.compare;

import java.time.LocalDate;

public final class CompareDtos {

    private CompareDtos() {
    }

    /**
     * Averages for one period. Food and water averages only count days that have
     * something logged, so a forgotten day doesn't look like a day of eating nothing.
     * Weight fields are null when there's no weigh-in in the period.
     */
    public record PeriodStats(LocalDate from, LocalDate to, int days,
                              int daysWithFood, Integer avgCalories, Integer avgProteinG,
                              int daysWithWater, Integer avgWaterMl,
                              long workouts, double workoutsPerWeek,
                              int weighIns, Double startWeightKg, Double endWeightKg, Double avgWeightKg) {
    }

    public record CompareResponse(PeriodStats a, PeriodStats b) {
    }
}
