package com.liftr.workout.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExerciseHistoryEntry(Long workoutId, String workoutName, LocalDate workoutDate,
                                   int sets, int reps, BigDecimal weightKg) {
}
