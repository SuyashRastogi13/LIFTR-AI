package com.liftr.dashboard;

import com.liftr.hydration.HydrationService;
import com.liftr.hydration.dto.DailyHydrationResponse;
import com.liftr.nutrition.NutritionService;
import com.liftr.nutrition.dto.DailyNutritionResponse;
import com.liftr.plan.PlanService;
import com.liftr.progress.ProgressRange;
import com.liftr.progress.ProgressService;
import com.liftr.progress.dto.ProgressHistoryResponse;
import com.liftr.progress.dto.ProgressResponse;
import com.liftr.user.User;
import com.liftr.user.UserProfile;
import com.liftr.user.UserProfileRepository;
import com.liftr.user.UserService;
import com.liftr.workout.WorkoutService;
import com.liftr.workout.dto.WorkoutStats;
import com.liftr.workout.dto.WorkoutSummary;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/** Builds the dashboard by reusing each module's service, so no business logic is duplicated here. */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private static final int RECENT_LIMIT = 6;

    private final UserService userService;
    private final UserProfileRepository profileRepository;
    private final NutritionService nutritionService;
    private final HydrationService hydrationService;
    private final WorkoutService workoutService;
    private final PlanService planService;
    private final ProgressService progressService;

    @Transactional(readOnly = true)
    public DashboardResponse summary(Long userId, LocalDate today, ZoneId zone) {
        User user = userService.getUser(userId);
        Optional<UserProfile> profile = profileRepository.findByUserId(userId);

        DailyNutritionResponse food = nutritionService.daily(userId, today, zone);
        DailyHydrationResponse water = hydrationService.daily(userId, today, zone);
        WorkoutStats stats = workoutService.stats(userId, 8, today);

        return new DashboardResponse(
                today,
                user.getFullName(),
                profile.isPresent(),
                profile.map(UserProfile::getGoal).orElse(null),
                weight(userId, profile, today),
                new DashboardResponse.NutritionToday(food.totals(), food.targets(), food.entries().size()),
                new DashboardResponse.HydrationToday(water.totalMl(), water.goalMl(), water.percent()),
                new DashboardResponse.Workouts(stats.workoutsThisWeek(), stats.streakWeeks(), stats.totalWorkouts(), stats.weeks()),
                todayWorkout(userId, today),
                nutritionService.history(userId, today.minusDays(6), today, zone),
                hydrationService.history(userId, today.minusDays(6), today, zone),
                recentActivity(userId, food, water, zone));
    }

    private DashboardResponse.Weight weight(Long userId, Optional<UserProfile> profile, LocalDate today) {
        ProgressHistoryResponse quarter = progressService.history(userId, ProgressRange.QUARTER, today);
        BigDecimal current = progressService.latest(userId).map(ProgressResponse::weightKg)
                .orElse(profile.map(UserProfile::getWeightKg).orElse(null));

        LocalDate monthAgo = today.minusDays(29);
        List<ProgressResponse> lastMonth = quarter.entries().stream().filter(e -> !e.entryDate().isBefore(monthAgo)).toList();
        BigDecimal change = lastMonth.size() < 2 ? null
                : lastMonth.getLast().weightKg().subtract(lastMonth.getFirst().weightKg());

        List<DashboardResponse.Point> points = quarter.entries().stream()
                .map(e -> new DashboardResponse.Point(e.entryDate(), e.weightKg())).toList();
        return new DashboardResponse.Weight(current, change, points);
    }

    private DashboardResponse.TodayWorkout todayWorkout(Long userId, LocalDate today) {
        return planService.active(userId)
                .flatMap(plan -> plan.days().stream()
                        .filter(d -> d.dayOfWeek() == today.getDayOfWeek())
                        .findFirst()
                        .map(d -> new DashboardResponse.TodayWorkout(plan.id(), plan.name(), d.dayOfWeek().name(), d.exercises())))
                .orElse(null);
    }

    /** Latest things the user did, newest first: today's food and water, plus recent workouts. */
    private List<DashboardResponse.Activity> recentActivity(Long userId, DailyNutritionResponse food,
                                                            DailyHydrationResponse water, ZoneId zone) {
        List<DashboardResponse.Activity> items = new ArrayList<>();
        food.entries().forEach(e -> items.add(new DashboardResponse.Activity("FOOD",
                e.foodName() + " · " + e.calories().stripTrailingZeros().toPlainString() + " kcal", e.consumedAt())));
        water.entries().forEach(e -> items.add(new DashboardResponse.Activity("WATER",
                e.amountMl() + " ml water", e.consumedAt())));
        for (WorkoutSummary w : workoutService.list(userId, 0, 3).items()) {
            items.add(new DashboardResponse.Activity("WORKOUT", w.name() + " · " + w.exerciseCount() + (w.exerciseCount() == 1 ? " exercise" : " exercises"),
                    w.workoutDate().atTime(12, 0).atZone(zone).toInstant()));
        }
        return items.stream()
                .sorted(Comparator.comparing(DashboardResponse.Activity::at).reversed())
                .limit(RECENT_LIMIT)
                .toList();
    }
}
