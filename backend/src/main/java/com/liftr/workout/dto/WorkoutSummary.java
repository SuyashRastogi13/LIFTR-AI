package com.liftr.workout.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Row in the workout history list. */
public record WorkoutSummary(Long id, String name, LocalDate workoutDate, Integer durationMin,
                             int exerciseCount, BigDecimal totalVolumeKg) {
}
