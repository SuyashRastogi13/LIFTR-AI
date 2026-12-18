package com.liftr.workout.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record WorkoutRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull LocalDate workoutDate,
        @Min(1) @Max(600) Integer durationMin,
        @Size(max = 1000) String notes,
        // @Valid makes validation look inside each list item too.
        @NotEmpty @Size(max = 30) List<@Valid Item> exercises) {

    public record Item(
            @NotNull Long exerciseId,
            @NotNull @Min(1) @Max(20) Integer sets,
            @NotNull @Min(1) @Max(100) Integer reps,
            @DecimalMin("0") @DecimalMax("1000") BigDecimal weightKg,
            @Size(max = 500) String notes) {
    }
}
