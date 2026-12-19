package com.liftr.achievement;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AchievementApiTest extends IntegrationTest {

    private long exerciseId(String token, String name) throws Exception {
        String body = mvc.perform(auth(get("/api/exercises").param("query", name), token)).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get(0).get("id").asLong();
    }

    private void logWorkout(String token, LocalDate date, long exerciseId, double weight) throws Exception {
        mvc.perform(withJson(auth(post("/api/workouts"), token), Map.of(
                        "name", "Push day", "workoutDate", date.toString(),
                        "exercises", List.of(Map.of("exerciseId", exerciseId, "sets", 3, "reps", 8, "weightKg", weight)))))
                .andExpect(status().isCreated());
    }

    @Test
    void newUserStartsAtLevelOneWithNothingEarned() throws Exception {
        String token = registerUserWithProfile();
        mvc.perform(auth(get("/api/achievements"), token).header("X-Timezone", "UTC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.xp").value(0))
                .andExpect(jsonPath("$.level").value(1))
                .andExpect(jsonPath("$.title").value("Beginner"))
                .andExpect(jsonPath("$.levelSpan").value(100))
                .andExpect(jsonPath("$.dayStreak").value(0))
                .andExpect(jsonPath("$.badges[0].earned").value(false));
        mvc.perform(get("/api/achievements")).andExpect(status().isUnauthorized());
    }

    @Test
    void workoutsRecordsAndStreaksEarnXpForThisUserOnly() throws Exception {
        String token = registerUserWithProfile();
        String other = registerUserWithProfile();
        long bench = exerciseId(token, "Barbell bench press");
        LocalDate today = LocalDate.now(java.time.ZoneOffset.UTC);
        logWorkout(token, today.minusDays(2), bench, 60);
        logWorkout(token, today.minusDays(1), bench, 65); // a new record
        logWorkout(token, today, bench, 62.5);            // not a record
        mvc.perform(withJson(auth(post("/api/progress"), token), Map.of("entryDate", today.toString(), "weightKg", 80)))
                .andExpect(status().isCreated());

        // 3 workouts × 50 + 1 record × 25 + 1 weigh-in × 10 = 185 XP → level 2 (needs 100), 85 into a 200 span.
        mvc.perform(auth(get("/api/achievements"), token).header("X-Timezone", "UTC"))
                .andExpect(jsonPath("$.xp").value(185))
                .andExpect(jsonPath("$.level").value(2))
                .andExpect(jsonPath("$.levelXp").value(85))
                .andExpect(jsonPath("$.levelSpan").value(200))
                .andExpect(jsonPath("$.dayStreak").value(3))
                .andExpect(jsonPath("$.loggedToday").value(true))
                .andExpect(jsonPath("$.badges[?(@.key=='first-workout')].earned").value(true))
                .andExpect(jsonPath("$.badges[?(@.key=='streak-3')].earned").value(true))
                .andExpect(jsonPath("$.badges[?(@.key=='pr-1')].earned").value(true))
                .andExpect(jsonPath("$.badges[?(@.key=='workouts-10')].current").value(3));

        mvc.perform(auth(get("/api/achievements"), other)).andExpect(jsonPath("$.xp").value(0));
    }

    @Test
    void levelCurveAndStreakMaths() {
        assertThat(AchievementService.levelFor(0)).isEqualTo(1);
        assertThat(AchievementService.levelFor(99)).isEqualTo(1);
        assertThat(AchievementService.levelFor(100)).isEqualTo(2);
        assertThat(AchievementService.levelFor(300)).isEqualTo(3);
        assertThat(AchievementService.levelFor(599)).isEqualTo(3);
        LocalDate d = LocalDate.of(2027, 1, 10);
        Set<LocalDate> days = Set.of(d, d.minusDays(1), d.minusDays(2), d.minusDays(5), d.minusDays(6));
        assertThat(AchievementService.streakEndingAt(days, d)).isEqualTo(3);
        assertThat(AchievementService.bestStreak(days)).isEqualTo(3);
    }
}
