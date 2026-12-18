package com.liftr.user.dto;

import com.liftr.user.*;

import java.math.BigDecimal;

public record ProfileResponse(
        String fullName, Integer age, BigDecimal heightCm, BigDecimal weightKg, Sex sex, Goal goal,
        ActivityLevel activityLevel, Experience experience, Integer workoutDays,
        DietaryPreference dietaryPreference, String dietaryRestrictions,
        Integer calorieTarget, Integer proteinTargetG, Integer carbsTargetG, Integer fatTargetG, Integer waterGoalMl) {

    public static ProfileResponse from(UserProfile p, String fullName) {
        return new ProfileResponse(fullName, p.getAge(), p.getHeightCm(), p.getWeightKg(), p.getSex(), p.getGoal(),
                p.getActivityLevel(), p.getExperience(), p.getWorkoutDays(), p.getDietaryPreference(),
                p.getDietaryRestrictions(), p.getCalorieTarget(), p.getProteinTargetG(), p.getCarbsTargetG(),
                p.getFatTargetG(), p.getWaterGoalMl());
    }
}
