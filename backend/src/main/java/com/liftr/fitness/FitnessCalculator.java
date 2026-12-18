package com.liftr.fitness;

import com.liftr.user.ActivityLevel;
import com.liftr.user.Goal;
import com.liftr.user.Sex;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Pure calculation logic: no database, no HTTP. That makes it easy to unit test.
 * All results are population-level ESTIMATES, not measurements.
 */
@Component
@RequiredArgsConstructor
public class FitnessCalculator {

    private static final int KCAL_PER_G_PROTEIN = 4;
    private static final int KCAL_PER_G_CARBS = 4;
    private static final int KCAL_PER_G_FAT = 9;

    private final FitnessProperties props;

    /** BMI = weight (kg) / height (m)^2, rounded to one decimal. */
    public double bmi(double weightKg, double heightCm) {
        double heightM = heightCm / 100.0;
        return round1(weightKg / (heightM * heightM));
    }

    /** WHO adult categories. */
    public String bmiCategory(double bmi) {
        if (bmi < 18.5) return "Underweight";
        if (bmi < 25.0) return "Normal weight";
        if (bmi < 30.0) return "Overweight";
        return "Obesity";
    }

    /** Mifflin-St Jeor: 10w + 6.25h - 5a + 5 (men) or - 161 (women). kg, cm, years. */
    public int bmr(Sex sex, double weightKg, double heightCm, int age) {
        double base = 10 * weightKg + 6.25 * heightCm - 5 * age;
        return (int) Math.round(sex == Sex.MALE ? base + 5 : base - 161);
    }

    public double activityFactor(ActivityLevel level) {
        Double factor = props.activityFactors().get(level);
        if (factor == null) {
            throw new IllegalStateException("No activity factor configured for " + level);
        }
        return factor;
    }

    /** TDEE = BMR x activity factor. */
    public int tdee(int bmr, ActivityLevel level) {
        return (int) Math.round(bmr * activityFactor(level));
    }

    /**
     * Starting daily targets for a goal. The calorie change is a percentage of TDEE,
     * capped in kcal, and never below max(BMR, the configured floor).
     */
    public Targets targets(Sex sex, double weightKg, int bmr, int tdee, Goal goal) {
        FitnessProperties.GoalRule rule = props.goals().get(goal);
        if (rule == null) {
            throw new IllegalStateException("No goal rule configured for " + goal);
        }

        double change = tdee * rule.calorieChange();
        change = Math.max(-rule.maxCalorieChange(), Math.min(rule.maxCalorieChange(), change));
        int floor = Math.max(bmr, sex == Sex.MALE ? props.minCaloriesMale() : props.minCaloriesFemale());
        int calories = roundTo10(Math.max(floor, tdee + change));

        int protein = (int) Math.round(weightKg * rule.proteinPerKg());
        int fat = (int) Math.round(calories * props.fatShare() / KCAL_PER_G_FAT);
        int carbKcal = calories - protein * KCAL_PER_G_PROTEIN - fat * KCAL_PER_G_FAT;
        int carbs = Math.max(0, Math.round((float) carbKcal / KCAL_PER_G_CARBS));

        return new Targets(calories, protein, carbs, fat);
    }

    public record Targets(int calories, int proteinG, int carbsG, int fatG) {
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private static int roundTo10(double v) {
        return (int) (Math.round(v / 10.0) * 10);
    }
}
