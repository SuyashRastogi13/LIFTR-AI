package com.liftr.workout.dto;

import com.liftr.workout.MuscleGroup;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Heaviest weight lifted for an exercise (ties broken by more reps, then the earliest date). */
public record PersonalRecord(Long exerciseId, String exerciseName, MuscleGroup muscleGroup,
                             BigDecimal weightKg, int reps, LocalDate achievedOn) {
}
