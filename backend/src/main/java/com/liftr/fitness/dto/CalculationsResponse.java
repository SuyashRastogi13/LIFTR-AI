package com.liftr.fitness.dto;

import java.util.List;

public record CalculationsResponse(
        double bmi,
        String bmiCategory,
        int bmr,
        double activityFactor,
        int tdee,
        List<String> notes) {
}
