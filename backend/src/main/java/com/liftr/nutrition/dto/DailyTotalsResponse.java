package com.liftr.nutrition.dto;

import java.time.LocalDate;

public record DailyTotalsResponse(LocalDate date, NutritionTotals totals, int entryCount) {
}
