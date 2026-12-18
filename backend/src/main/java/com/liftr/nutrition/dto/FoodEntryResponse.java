package com.liftr.nutrition.dto;

import com.liftr.nutrition.FoodEntry;
import com.liftr.nutrition.MealType;

import java.math.BigDecimal;
import java.time.Instant;

public record FoodEntryResponse(Long id, Long foodId, String foodName, MealType mealType, BigDecimal servings,
                                BigDecimal calories, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG,
                                Instant consumedAt) {

    public static FoodEntryResponse from(FoodEntry e) {
        return new FoodEntryResponse(e.getId(), e.getFood() == null ? null : e.getFood().getId(), e.getFoodName(),
                e.getMealType(), e.getServings(), e.getCalories(), e.getProteinG(), e.getCarbsG(), e.getFatG(),
                e.getConsumedAt());
    }
}
