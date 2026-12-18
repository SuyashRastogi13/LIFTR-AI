package com.liftr.nutrition.dto;

import com.liftr.nutrition.Food;

import java.math.BigDecimal;

/** A catalogue food. Values are per serving and are estimates. */
public record FoodResponse(Long id, String name, String servingDesc,
                           BigDecimal calories, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {

    public static FoodResponse from(Food f) {
        return new FoodResponse(f.getId(), f.getName(), f.getServingDesc(),
                f.getCalories(), f.getProteinG(), f.getCarbsG(), f.getFatG());
    }
}
