package com.liftr.ai;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * A compact summary of the user's profile and last 7 days, built from their
 * own records. It is sent to the AI as context, and also used for the
 * data-only answer when the AI is unavailable.
 */
public record WeekSnapshot(
        LocalDate today,
        String firstName,
        Integer age, String sex, BigDecimal heightCm, BigDecimal weightKg,
        String goal, String activityLevel, String experience, Integer workoutDaysPerWeek,
        String dietaryPreference, String dietaryRestrictions,
        int calorieTarget, int proteinTargetG, int waterGoalMl,
        int daysWithFood, Integer avgCalories, Integer avgProteinG,
        int daysWithWater, Integer avgWaterMl,
        List<String> workoutsThisWeek,
        BigDecimal weightChange30DaysKg, int weighIns30Days,
        String activePlan, List<String> activePlanDays) {

    /** Plain text for the prompt. Only facts; the model is told to treat it as data. */
    public String toPromptText() {
        StringBuilder sb = new StringBuilder();
        sb.append("Today: ").append(today).append(" (").append(today.getDayOfWeek()).append(")\n");
        sb.append("Name: ").append(firstName).append('\n');
        sb.append("Profile: ").append(age).append(" y, ").append(sex).append(", ")
                .append(heightCm).append(" cm, ").append(weightKg).append(" kg\n");
        sb.append("Goal: ").append(goal).append("; activity: ").append(activityLevel)
                .append("; experience: ").append(experience)
                .append("; wants to train ").append(workoutDaysPerWeek == null ? "?" : workoutDaysPerWeek).append(" days/week\n");
        sb.append("Diet: ").append(dietaryPreference);
        if (dietaryRestrictions != null) {
            sb.append("; restrictions: ").append(dietaryRestrictions);
        }
        sb.append('\n');
        sb.append("Daily targets: ").append(calorieTarget).append(" kcal, ").append(proteinTargetG)
                .append(" g protein, ").append(waterGoalMl).append(" ml water\n");
        sb.append("Last 7 days food: ").append(daysWithFood).append(" of 7 days logged");
        if (avgCalories != null) {
            sb.append(", average on logged days ").append(avgCalories).append(" kcal and ").append(avgProteinG).append(" g protein");
        }
        sb.append('\n');
        sb.append("Last 7 days water: ").append(daysWithWater).append(" of 7 days logged");
        if (avgWaterMl != null) {
            sb.append(", average on logged days ").append(avgWaterMl).append(" ml");
        }
        sb.append('\n');
        sb.append("Workouts in last 7 days (").append(workoutsThisWeek.size()).append("): ")
                .append(workoutsThisWeek.isEmpty() ? "none" : String.join("; ", workoutsThisWeek)).append('\n');
        sb.append("Weight last 30 days: ");
        if (weighIns30Days < 2) {
            sb.append("not enough weigh-ins for a trend (").append(weighIns30Days).append(")\n");
        } else {
            sb.append(weightChange30DaysKg.signum() > 0 ? "+" : "").append(weightChange30DaysKg)
                    .append(" kg over ").append(weighIns30Days).append(" weigh-ins\n");
        }
        sb.append("Active plan: ").append(activePlan == null ? "none" : activePlan + " (" + String.join(", ", activePlanDays) + ")").append('\n');
        return sb.toString();
    }
}
