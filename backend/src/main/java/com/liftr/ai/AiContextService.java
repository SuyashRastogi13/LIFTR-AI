package com.liftr.ai;

import com.liftr.hydration.HydrationService;
import com.liftr.hydration.dto.HydrationDay;
import com.liftr.nutrition.NutritionService;
import com.liftr.nutrition.dto.DailyTotalsResponse;
import com.liftr.plan.PlanService;
import com.liftr.plan.dto.PlanResponse;
import com.liftr.progress.ProgressRange;
import com.liftr.progress.ProgressService;
import com.liftr.progress.dto.ProgressHistoryResponse;
import com.liftr.user.ProfileService;
import com.liftr.user.dto.ProfileResponse;
import com.liftr.workout.WorkoutService;
import com.liftr.workout.dto.WorkoutSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Collects the user's own data for the AI. It only reads, through the same
 * services the API uses, so the AI sees exactly what the user sees and
 * nothing belonging to anyone else.
 */
@Service
@RequiredArgsConstructor
public class AiContextService {

    private final ProfileService profileService;
    private final NutritionService nutritionService;
    private final HydrationService hydrationService;
    private final WorkoutService workoutService;
    private final ProgressService progressService;
    private final PlanService planService;

    @Transactional(readOnly = true)
    public WeekSnapshot snapshot(Long userId, LocalDate today, ZoneId zone) {
        ProfileResponse p = profileService.getProfile(userId);
        LocalDate from = today.minusDays(6);

        List<DailyTotalsResponse> food = nutritionService.history(userId, from, today, zone).stream()
                .filter(d -> d.entryCount() > 0).toList();
        Integer avgCalories = food.isEmpty() ? null : average(food.stream().map(d -> d.totals().calories()).toList());
        Integer avgProtein = food.isEmpty() ? null : average(food.stream().map(d -> d.totals().proteinG()).toList());

        List<HydrationDay> water = hydrationService.history(userId, from, today, zone).stream()
                .filter(d -> d.totalMl() > 0).toList();
        Integer avgWater = water.isEmpty() ? null
                : (int) Math.round(water.stream().mapToInt(HydrationDay::totalMl).average().orElse(0));

        List<String> workouts = workoutService.list(userId, 0, 20).items().stream()
                .filter(w -> !w.workoutDate().isBefore(from) && !w.workoutDate().isAfter(today))
                .map(AiContextService::describe)
                .toList();

        ProgressHistoryResponse.Summary weight = progressService.history(userId, ProgressRange.MONTH, today).summary();

        PlanResponse plan = planService.active(userId).orElse(null);
        List<String> planDays = plan == null ? List.of() : plan.days().stream()
                .map(d -> d.dayOfWeek().name() + ": " + d.exercises().stream()
                        .map(i -> i.exerciseName() + " " + i.sets() + "x" + i.reps()).reduce((a, b) -> a + ", " + b).orElse(""))
                .toList();

        String firstName = p.fullName() == null ? "there" : p.fullName().trim().split("\\s+")[0];
        return new WeekSnapshot(today, firstName, p.age(), name(p.sex()), p.heightCm(), p.weightKg(),
                name(p.goal()), name(p.activityLevel()), name(p.experience()), p.workoutDays(),
                name(p.dietaryPreference()), p.dietaryRestrictions(),
                orZero(p.calorieTarget()), orZero(p.proteinTargetG()), orZero(p.waterGoalMl()),
                food.size(), avgCalories, avgProtein, water.size(), avgWater, workouts,
                weight.weightChangeKg(), weight.entryCount(),
                plan == null ? null : plan.name(), planDays);
    }

    private static String describe(WorkoutSummary w) {
        String s = w.workoutDate().getDayOfWeek() + " " + w.name() + " (" + w.exerciseCount() + " exercises";
        if (w.durationMin() != null) {
            s += ", " + w.durationMin() + " min";
        }
        return s + ")";
    }

    private static Integer average(List<BigDecimal> values) {
        BigDecimal sum = values.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(values.size()), 0, RoundingMode.HALF_UP).intValue();
    }

    private static String name(Enum<?> e) {
        return e == null ? "not set" : e.name();
    }

    private static int orZero(Integer i) {
        return i == null ? 0 : i;
    }
}
