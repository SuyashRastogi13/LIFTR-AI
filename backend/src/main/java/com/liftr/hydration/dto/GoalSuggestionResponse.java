package com.liftr.hydration.dto;

/**
 * A suggested daily water goal worked out from body weight.
 *
 * @param weightKg        weight used (latest Progress entry, else the profile)
 * @param baseMl          35 ml per kg of body weight
 * @param creatineExtraMl extra for creatine users (0 if they don't take it)
 * @param suggestedMl     base + extra, rounded to 50 ml
 * @param currentGoalMl   the goal the user has set now
 */
public record GoalSuggestionResponse(boolean takesCreatine, double weightKg, int baseMl, int creatineExtraMl,
                                     int suggestedMl, int currentGoalMl, String note) {
}
