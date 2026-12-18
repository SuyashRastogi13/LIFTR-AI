package com.liftr.dashboard;

import com.liftr.hydration.dto.HydrationDay;
import com.liftr.nutrition.dto.DailyTotalsResponse;
import com.liftr.nutrition.dto.NutritionTotals;
import com.liftr.plan.dto.PlanResponse;
import com.liftr.user.Goal;
import com.liftr.workout.dto.WorkoutStats;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Everything the dashboard shows, in one response, so the page makes a single API call.
 * Fields are null when there's no data yet (the frontend shows an empty state).
 */
public record DashboardResponse(
        LocalDate date,
        String fullName,
        boolean profileCompleted,
        Goal goal,
        Weight weight,
        NutritionToday nutrition,
        HydrationToday hydration,
        Workouts workouts,
        TodayWorkout todayWorkout,
        List<DailyTotalsResponse> caloriesLast7Days,
        List<HydrationDay> hydrationLast7Days,
        List<Activity> recentActivity) {

    public record Weight(BigDecimal currentKg, BigDecimal changeLast30DaysKg, List<Point> last90Days) {
    }

    public record Point(LocalDate date, BigDecimal weightKg) {
    }

    public record NutritionToday(NutritionTotals totals, NutritionTotals targets, int entryCount) {
    }

    public record HydrationToday(int totalMl, int goalMl, int percent) {
    }

    public record Workouts(long thisWeek, int streakWeeks, long total, List<WorkoutStats.Week> last8Weeks) {
    }

    /** The active plan's exercises for today's weekday, if the plan trains today. */
    public record TodayWorkout(Long planId, String planName, String dayOfWeek, List<PlanResponse.Item> exercises) {
    }

    public record Activity(String type, String title, Instant at) {
    }
}
