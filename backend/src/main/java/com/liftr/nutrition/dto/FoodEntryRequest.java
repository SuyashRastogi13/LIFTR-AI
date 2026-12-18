package com.liftr.nutrition.dto;

import com.liftr.nutrition.MealType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Log a food. Two ways:
 *  1. From the catalogue: send foodId (nutrition values are taken from the catalogue).
 *  2. Custom food: leave foodId empty and send foodName plus per-serving calories and macros.
 * consumedAt is optional and defaults to now.
 */
public record FoodEntryRequest(
        Long foodId,
        @Size(max = 120) String foodName,
        @NotNull MealType mealType,
        @NotNull @DecimalMin(value = "0.1") @DecimalMax("20") BigDecimal servings,
        @DecimalMin("0") @DecimalMax("3000") BigDecimal calories,
        @DecimalMin("0") @DecimalMax("300") BigDecimal proteinG,
        @DecimalMin("0") @DecimalMax("500") BigDecimal carbsG,
        @DecimalMin("0") @DecimalMax("300") BigDecimal fatG,
        @PastOrPresent Instant consumedAt) {

    /** Cross-field rule: a custom food needs a name and all four values. */
    @AssertTrue(message = "Choose a food from the list, or enter a name, calories, protein, carbs and fat")
    public boolean isCatalogueOrCompleteCustom() {
        return foodId != null
                || (foodName != null && !foodName.isBlank()
                    && calories != null && proteinG != null && carbsG != null && fatG != null);
    }
}
