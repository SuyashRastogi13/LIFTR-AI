package com.liftr.user.dto;

import com.liftr.user.*;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProfileRequest(
        @NotBlank @Size(max = 100) String fullName,
        @NotNull @Min(13) @Max(100) Integer age,
        @NotNull @DecimalMin("100.0") @DecimalMax("250.0") BigDecimal heightCm,
        @NotNull @DecimalMin("30.0") @DecimalMax("300.0") BigDecimal weightKg,
        @NotNull Sex sex,
        @NotNull Goal goal,
        @NotNull ActivityLevel activityLevel,
        @NotNull Experience experience,
        @NotNull @Min(1) @Max(7) Integer workoutDays,
        DietaryPreference dietaryPreference,
        @Size(max = 500) String dietaryRestrictions) {
}
