package com.liftr.nutrition.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * One day's log. targets is null if the user hasn't set a profile;
 * remaining = targets - totals (negative means over target).
 */
public record DailyNutritionResponse(LocalDate date, List<FoodEntryResponse> entries,
                                     NutritionTotals totals, NutritionTotals targets, NutritionTotals remaining) {
}
