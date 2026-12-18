package com.liftr.nutrition.dto;

import java.math.BigDecimal;

public record NutritionTotals(BigDecimal calories, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {

    public static final NutritionTotals ZERO =
            new NutritionTotals(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

    public NutritionTotals plus(BigDecimal kcal, BigDecimal p, BigDecimal c, BigDecimal f) {
        return new NutritionTotals(calories.add(kcal), proteinG.add(p), carbsG.add(c), fatG.add(f));
    }
}
