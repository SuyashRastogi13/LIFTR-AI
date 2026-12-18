package com.liftr.workout.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * @param weeks              one row per week (Monday start), oldest first
 * @param workoutsThisWeek   count for the current week
 * @param streakWeeks        consecutive weeks up to now with at least one workout
 */
public record WorkoutStats(List<Week> weeks, long workoutsThisWeek, int streakWeeks, long totalWorkouts) {

    public record Week(LocalDate weekStart, int workouts, int minutes, BigDecimal volumeKg) {
    }
}
