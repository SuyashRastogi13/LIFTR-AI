package com.liftr.fitness.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** User-edited targets. The bounds stop extreme values from being saved. */
public record UpdateTargetsRequest(
        @NotNull @Min(1200) @Max(5000) Integer calories,
        @NotNull @Min(30) @Max(300) Integer proteinG,
        @NotNull @Min(0) @Max(800) Integer carbsG,
        @NotNull @Min(20) @Max(250) Integer fatG,
        @NotNull @Min(500) @Max(8000) Integer waterMl) {
}
