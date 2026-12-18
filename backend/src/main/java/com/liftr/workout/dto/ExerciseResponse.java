package com.liftr.workout.dto;

import com.liftr.workout.Equipment;
import com.liftr.workout.Exercise;
import com.liftr.workout.MuscleGroup;

public record ExerciseResponse(Long id, String name, MuscleGroup muscleGroup, Equipment equipment, String description) {

    public static ExerciseResponse from(Exercise e) {
        return new ExerciseResponse(e.getId(), e.getName(), e.getMuscleGroup(), e.getEquipment(), e.getDescription());
    }
}
