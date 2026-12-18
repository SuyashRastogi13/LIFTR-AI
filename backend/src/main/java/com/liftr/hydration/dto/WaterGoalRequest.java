package com.liftr.hydration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record WaterGoalRequest(@NotNull @Min(500) @Max(8000) Integer goalMl) {
}
