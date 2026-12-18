package com.liftr.fitness;

import com.liftr.user.ActivityLevel;
import com.liftr.user.Goal;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

/**
 * Tunable numbers for the calculator, read from "app.fitness" in application.yml,
 * so they can be changed without touching code.
 *
 * @param activityFactors TDEE multiplier per activity level
 * @param goals           calorie change and protein per kg for each goal
 * @param fatShare        share of calories from fat (0.25 = 25%)
 * @param minCaloriesMale / minCaloriesFemale safety floors for the calorie target
 */
@ConfigurationProperties(prefix = "app.fitness")
public record FitnessProperties(
        Map<ActivityLevel, Double> activityFactors,
        Map<Goal, GoalRule> goals,
        double fatShare,
        int minCaloriesMale,
        int minCaloriesFemale) {

    /**
     * @param calorieChange   fraction of TDEE to add (+) or remove (-), e.g. -0.15
     * @param maxCalorieChange cap on the absolute change in kcal, e.g. 500
     * @param proteinPerKg    grams of protein per kg of body weight
     */
    public record GoalRule(double calorieChange, int maxCalorieChange, double proteinPerKg) {
    }
}
