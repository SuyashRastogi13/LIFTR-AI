package com.liftr.ai.meal;

import com.liftr.nutrition.MealType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Request and response shapes for AI meal ideas. */
public final class MealIdeaDtos {

    private MealIdeaDtos() {
    }

    /** @param note optional wish, e.g. "quick, no oven" (max 200 characters) */
    public record MealIdeasRequest(@NotNull MealType mealType, @Size(max = 200) String note) {
    }

    /** One idea. Values are estimates for the whole meal, so it can be logged as one serving. */
    public record MealIdea(String name, String description, List<String> ingredients,
                           int calories, int proteinG, int carbsG, int fatG) {
    }

    /**
     * @param aimCalories   roughly how many kcal the ideas were aimed at
     * @param leftCalories  calories left today (negative = over target), null without targets
     * @param fallback      true when the ideas come from the built-in list, not the AI
     */
    public record MealIdeasResponse(List<MealIdea> ideas, int aimCalories, Integer leftCalories,
                                    Integer leftProteinG, boolean fallback, String message) {
    }
}
