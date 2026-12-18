package com.liftr.workout.dto;

import com.liftr.workout.MuscleGroup;
import com.liftr.workout.Workout;
import com.liftr.workout.WorkoutExercise;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record WorkoutResponse(Long id, String name, LocalDate workoutDate, Integer durationMin, String notes,
                              Long planId, BigDecimal totalVolumeKg, List<Item> exercises) {

    public record Item(Long id, Long exerciseId, String exerciseName, MuscleGroup muscleGroup,
                       int sets, int reps, BigDecimal weightKg, String notes) {

        static Item from(WorkoutExercise we) {
            return new Item(we.getId(), we.getExercise().getId(), we.getExercise().getName(),
                    we.getExercise().getMuscleGroup(), we.getSets(), we.getReps(), we.getWeightKg(), we.getNotes());
        }
    }

    public static WorkoutResponse from(Workout w) {
        BigDecimal volume = w.getExercises().stream().map(WorkoutExercise::volume).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new WorkoutResponse(w.getId(), w.getName(), w.getWorkoutDate(), w.getDurationMin(), w.getNotes(),
                w.getPlanId(), volume, w.getExercises().stream().map(Item::from).toList());
    }
}
