package com.liftr.achievement;

import com.liftr.achievement.AchievementResponse.Badge;
import com.liftr.achievement.AchievementResponse.XpLine;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

/**
 * Turns the user's logs into XP, a level, streaks and badges.
 *
 * XP rules (also shown to the user, so they know how to earn it):
 *   workout logged       50 XP (at most 2 count per day)
 *   new personal record  25 XP (a heavier weight than ever before on an exercise)
 *   day with food logged 10 XP
 *   protein target hit   15 XP per day
 *   water goal hit       10 XP per day
 *   weigh-in             10 XP per entry
 *
 * Level L needs 100 × L more XP to reach L + 1, so level 2 is at 100 XP, level 3 at 300, level 4 at 600.
 * Every query is filtered by the user id taken from the JWT.
 */
@Service
@RequiredArgsConstructor
public class AchievementService {

    static final int WORKOUT_XP = 50, PR_XP = 25, FOOD_DAY_XP = 10, PROTEIN_DAY_XP = 15, WATER_DAY_XP = 10, WEIGH_IN_XP = 10;
    static final int MAX_WORKOUTS_PER_DAY = 2;

    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public AchievementResponse summary(Long userId, LocalDate today, ZoneId zone) {
        String tz = zone.getId();

        // Workouts per day (dates in the future can't be logged, but filter anyway).
        Map<LocalDate, Integer> workoutsPerDay = new HashMap<>();
        jdbc.query("SELECT workout_date, count(*) FROM workouts WHERE user_id = ? AND workout_date <= ? GROUP BY workout_date",
                rs -> { workoutsPerDay.put(rs.getObject(1, LocalDate.class), rs.getInt(2)); }, userId, today);
        long workouts = workoutsPerDay.values().stream().mapToLong(Integer::longValue).sum();
        long countedWorkouts = workoutsPerDay.values().stream().mapToLong(n -> Math.min(n, MAX_WORKOUTS_PER_DAY)).sum();

        // Protein per day in the user's time zone.
        Integer proteinTarget = jdbc.query("SELECT protein_target_g FROM user_profiles WHERE user_id = ?",
                rs -> rs.next() ? (Integer) rs.getObject(1) : null, userId);
        Integer waterGoal = jdbc.query("SELECT water_goal_ml FROM user_profiles WHERE user_id = ?",
                rs -> rs.next() ? rs.getInt(1) : null, userId);
        Map<LocalDate, BigDecimal> proteinPerDay = new HashMap<>();
        jdbc.query("SELECT (consumed_at AT TIME ZONE ?)::date AS d, sum(protein_g) FROM food_entries WHERE user_id = ? GROUP BY d",
                rs -> { proteinPerDay.put(rs.getObject(1, LocalDate.class), rs.getBigDecimal(2)); }, tz, userId);
        proteinPerDay.keySet().removeIf(d -> d.isAfter(today));
        long foodDays = proteinPerDay.size();
        long proteinDays = proteinTarget == null || proteinTarget <= 0 ? 0
                : proteinPerDay.values().stream().filter(p -> p.compareTo(BigDecimal.valueOf(proteinTarget)) >= 0).count();

        Map<LocalDate, Long> waterPerDay = new HashMap<>();
        jdbc.query("SELECT (consumed_at AT TIME ZONE ?)::date AS d, sum(amount_ml) FROM water_entries WHERE user_id = ? GROUP BY d",
                rs -> { waterPerDay.put(rs.getObject(1, LocalDate.class), rs.getLong(2)); }, tz, userId);
        waterPerDay.keySet().removeIf(d -> d.isAfter(today));
        int goal = waterGoal != null ? waterGoal : 2500;
        long waterDays = waterPerDay.values().stream().filter(ml -> ml >= goal).count();

        List<LocalDate> weighIns = jdbc.queryForList(
                "SELECT entry_date FROM progress_entries WHERE user_id = ? AND entry_date <= ?", LocalDate.class, userId, today);

        long records = countRecords(userId, today);

        // Streak: any log at all counts for the day.
        Set<LocalDate> active = new HashSet<>(workoutsPerDay.keySet());
        active.addAll(proteinPerDay.keySet());
        active.addAll(waterPerDay.keySet());
        active.addAll(weighIns);
        boolean loggedToday = active.contains(today);
        int dayStreak = streakEndingAt(active, loggedToday ? today : today.minusDays(1));
        int bestStreak = bestStreak(active);

        List<XpLine> lines = List.of(
                new XpLine("workouts", "Workouts logged", countedWorkouts, WORKOUT_XP, countedWorkouts * WORKOUT_XP),
                new XpLine("records", "New personal records", records, PR_XP, records * PR_XP),
                new XpLine("food", "Days with food logged", foodDays, FOOD_DAY_XP, foodDays * FOOD_DAY_XP),
                new XpLine("protein", "Days protein target hit", proteinDays, PROTEIN_DAY_XP, proteinDays * PROTEIN_DAY_XP),
                new XpLine("water", "Days water goal hit", waterDays, WATER_DAY_XP, waterDays * WATER_DAY_XP),
                new XpLine("weighins", "Weigh-ins", weighIns.size(), WEIGH_IN_XP, (long) weighIns.size() * WEIGH_IN_XP));
        long xp = lines.stream().mapToLong(XpLine::xp).sum();
        int level = levelFor(xp);
        long levelStart = xpForLevel(level);

        List<Badge> badges = List.of(
                badge("first-workout", "First workout", "Log your first workout", "train", workouts, 1),
                badge("workouts-10", "Ten sessions", "Log 10 workouts", "train", workouts, 10),
                badge("workouts-50", "Fifty sessions", "Log 50 workouts", "train", workouts, 50),
                badge("streak-3", "Warming up", "Log something 3 days in a row", "energy", bestStreak, 3),
                badge("streak-7", "Full week", "Log something 7 days in a row", "energy", bestStreak, 7),
                badge("streak-30", "Habit made", "Log something 30 days in a row", "energy", bestStreak, 30),
                badge("pr-1", "New best", "Beat a previous best lift", "weight", records, 1),
                badge("pr-10", "Getting stronger", "Set 10 personal records", "weight", records, 10),
                badge("protein-7", "Protein pro", "Hit your protein target on 7 days", "brand", proteinDays, 7),
                badge("water-7", "Well hydrated", "Reach your water goal on 7 days", "water", waterDays, 7),
                badge("food-30", "Food diary", "Log food on 30 days", "energy", foodDays, 30),
                badge("weigh-10", "Steady tracker", "Add 10 weigh-ins", "weight", weighIns.size(), 10),
                badge("level-5", "Level 5", "Reach level 5", "brand", level, 5),
                badge("level-10", "Level 10", "Reach level 10", "brand", level, 10));

        return new AchievementResponse(xp, level, titleFor(level), xp - levelStart, xpForLevel(level + 1) - levelStart,
                dayStreak, bestStreak, loggedToday, lines, badges);
    }

    /** Counts the times a lift beat every earlier lift of the same exercise. The first lift is a starting point, not a record. */
    long countRecords(Long userId, LocalDate today) {
        Map<Long, BigDecimal> best = new HashMap<>();
        long[] records = {0};
        jdbc.query("""
                SELECT we.exercise_id, max(we.weight_kg)
                FROM workout_exercises we JOIN workouts w ON w.id = we.workout_id
                WHERE w.user_id = ? AND w.workout_date <= ? AND we.weight_kg > 0
                GROUP BY w.workout_date, w.id, we.exercise_id
                ORDER BY w.workout_date, w.id""", rs -> {
            long exercise = rs.getLong(1);
            BigDecimal weight = rs.getBigDecimal(2);
            BigDecimal previous = best.get(exercise);
            if (previous == null || weight.compareTo(previous) > 0) {
                if (previous != null) records[0]++;
                best.put(exercise, weight);
            }
        }, userId, today);
        return records[0];
    }

    /** Total XP needed to reach a level: 0, 100, 300, 600, 1000 … */
    static long xpForLevel(int level) {
        return 50L * level * (level - 1);
    }

    static int levelFor(long xp) {
        int level = 1;
        while (xpForLevel(level + 1) <= xp) level++;
        return level;
    }

    static String titleFor(int level) {
        if (level >= 20) return "Elite";
        if (level >= 10) return "Athlete";
        if (level >= 5) return "Committed";
        if (level >= 3) return "Regular";
        return "Beginner";
    }

    static int streakEndingAt(Set<LocalDate> days, LocalDate end) {
        int n = 0;
        for (LocalDate d = end; days.contains(d); d = d.minusDays(1)) n++;
        return n;
    }

    static int bestStreak(Set<LocalDate> days) {
        int best = 0;
        for (LocalDate d : days) {
            if (days.contains(d.minusDays(1))) continue; // only count from the start of each run
            int n = 0;
            for (LocalDate x = d; days.contains(x); x = x.plusDays(1)) n++;
            best = Math.max(best, n);
        }
        return best;
    }

    private static Badge badge(String key, String name, String description, String tone, long current, long target) {
        return new Badge(key, name, description, tone, Math.min(current, target), target, current >= target);
    }
}
