package com.liftr.dashboard;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DashboardApiTest extends IntegrationTest {

    @Test
    void newUserGetsEmptyButValidDashboard() throws Exception {
        String token = registerUser();
        mvc.perform(auth(get("/api/dashboard/summary"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileCompleted").value(false))
                .andExpect(jsonPath("$.weight.currentKg").doesNotExist())
                .andExpect(jsonPath("$.nutrition.totals.calories").value(0))
                .andExpect(jsonPath("$.nutrition.targets").doesNotExist())
                .andExpect(jsonPath("$.hydration.goalMl").value(2500))
                .andExpect(jsonPath("$.workouts.total").value(0))
                .andExpect(jsonPath("$.workouts.last8Weeks.length()").value(8))
                .andExpect(jsonPath("$.caloriesLast7Days.length()").value(7))
                .andExpect(jsonPath("$.todayWorkout").doesNotExist())
                .andExpect(jsonPath("$.recentActivity").isEmpty());
    }

    @Test
    void dashboardReflectsTodaysLogs() throws Exception {
        String token = registerUserWithProfile();
        String now = Instant.now().minusSeconds(60).toString();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);

        String food = mvc.perform(auth(get("/api/foods").param("query", "Banana"), token)).andReturn().getResponse().getContentAsString();
        long banana = json.readTree(food).get(0).get("id").asLong();
        mvc.perform(withJson(auth(post("/api/nutrition/entries"), token),
                Map.of("foodId", banana, "mealType", "SNACK", "servings", 1, "consumedAt", now))).andExpect(status().isCreated());
        mvc.perform(withJson(auth(post("/api/hydration/entries"), token), Map.of("amountMl", 500, "consumedAt", now)))
                .andExpect(status().isCreated());
        mvc.perform(withJson(auth(post("/api/progress"), token), Map.of("entryDate", today.toString(), "weightKg", 79.2)))
                .andExpect(status().isCreated());

        // Active plan that trains every day, so "today's workout" always has something.
        String templates = mvc.perform(auth(get("/api/workout-plans/templates"), token)).andReturn().getResponse().getContentAsString();
        ObjectNode t = (ObjectNode) json.readTree(templates).get(0);
        var exercises = t.get("days").get(0).get("exercises");
        var days = List.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY").stream()
                .map(d -> Map.of("dayOfWeek", d, "exercises", exercises)).toList();
        mvc.perform(withJson(auth(post("/api/workout-plans"), token), Map.of("name", "Daily", "active", true, "days", days)))
                .andExpect(status().isCreated());

        mvc.perform(auth(get("/api/dashboard/summary"), token).header("X-Timezone", "UTC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profileCompleted").value(true))
                .andExpect(jsonPath("$.goal").value("WEIGHT_LOSS"))
                .andExpect(jsonPath("$.weight.currentKg").value(79.2))
                .andExpect(jsonPath("$.nutrition.totals.calories").value(105.0))
                .andExpect(jsonPath("$.nutrition.targets.calories").value(2380))
                .andExpect(jsonPath("$.hydration.totalMl").value(500))
                .andExpect(jsonPath("$.hydration.percent").value(20))
                .andExpect(jsonPath("$.todayWorkout.planName").value("Daily"))
                .andExpect(jsonPath("$.todayWorkout.exercises.length()").value(5))
                .andExpect(jsonPath("$.caloriesLast7Days[6].totals.calories").value(105.0))
                .andExpect(jsonPath("$.recentActivity.length()").value(2));
    }
}
