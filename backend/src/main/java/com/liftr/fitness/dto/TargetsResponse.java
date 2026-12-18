package com.liftr.fitness.dto;

/** The user's current daily targets, plus what the calculator suggests, so the UI can offer "reset to suggested". */
public record TargetsResponse(
        int calories, int proteinG, int carbsG, int fatG, int waterMl,
        int suggestedCalories, int suggestedProteinG, int suggestedCarbsG, int suggestedFatG) {
}
