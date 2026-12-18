package com.liftr.ai.dto;

import com.liftr.workout.Equipment;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Set;

/**
 * What the user wants from a generated plan.
 *
 * @param equipment what they have access to; empty means a full gym
 * @param focus     optional free text, e.g. "stronger legs" or "bad left knee, avoid jumping"
 */
public record PlanGenerateRequest(
        @NotNull @Min(2) @Max(6) Integer daysPerWeek,
        @NotNull @Min(20) @Max(120) Integer sessionMinutes,
        Set<Equipment> equipment,
        @Size(max = 300) String focus) {
}
