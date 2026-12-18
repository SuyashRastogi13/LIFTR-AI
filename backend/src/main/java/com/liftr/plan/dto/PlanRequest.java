package com.liftr.plan.dto;

import com.liftr.plan.PlanSource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.List;

/** Create or edit a plan. The same shape is returned by the templates and the AI generator, so it can be saved as-is or edited first. */
public record PlanRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 1000) String description,
        PlanSource source,
        boolean active,
        @NotEmpty @Size(max = 7) List<@Valid Day> days) {

    public record Day(
            @NotNull DayOfWeek dayOfWeek,
            @NotEmpty @Size(max = 12) List<@Valid Item> exercises) {
    }

    public record Item(
            @NotNull Long exerciseId,
            @NotNull @Min(1) @Max(10) Integer sets,
            @NotBlank @Pattern(regexp = "^\\d{1,2}(-\\d{1,2})?$", message = "use a number like 10 or a range like 8-12") String reps,
            @DecimalMin("0") @DecimalMax("1000") BigDecimal targetWeightKg,
            @Min(15) @Max(600) Integer restSeconds) {
    }
}
