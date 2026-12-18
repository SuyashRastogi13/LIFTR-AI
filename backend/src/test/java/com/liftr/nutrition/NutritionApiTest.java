package com.liftr.nutrition;

import com.fasterxml.jackson.databind.JsonNode;
import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NutritionApiTest extends IntegrationTest {

    private long foodId(String token, String query) throws Exception {
        String body = mvc.perform(auth(get("/api/foods").param("query", query), token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get(0).get("id").asLong();
    }

    private long logCatalogueFood(String token, long foodId, double servings, String date) throws Exception {
        String body = mvc.perform(withJson(auth(post("/api/nutrition/entries"), token).header("X-Timezone", "Asia/Kolkata"),
                        Map.of("foodId", foodId, "mealType", "LUNCH", "servings", servings,
                                "consumedAt", date + "T07:00:00Z")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    @Test
    void searchFindsSeededFoods() throws Exception {
        String token = registerUser();
        mvc.perform(auth(get("/api/foods").param("query", "paneer"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Paneer"));
    }

    @Test
    void catalogueEntryMultipliesValuesByServings() throws Exception {
        String token = registerUser();
        long egg = foodId(token, "Egg, whole");   // 78 kcal, 6.3 g protein per egg

        mvc.perform(withJson(auth(post("/api/nutrition/entries"), token),
                        Map.of("foodId", egg, "mealType", "BREAKFAST", "servings", 2)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.foodName").value("Egg, whole, boiled"))
                .andExpect(jsonPath("$.calories").value(156.0))
                .andExpect(jsonPath("$.proteinG").value(12.6));
    }

    @Test
    void customEntryNeedsAllValues() throws Exception {
        String token = registerUser();
        mvc.perform(withJson(auth(post("/api/nutrition/entries"), token),
                        Map.of("foodName", "Homemade shake", "mealType", "SNACK", "servings", 1, "calories", 300)))
                .andExpect(status().isBadRequest());

        mvc.perform(withJson(auth(post("/api/nutrition/entries"), token),
                        Map.of("foodName", "Homemade shake", "mealType", "SNACK", "servings", 1,
                                "calories", 300, "proteinG", 25, "carbsG", 30, "fatG", 8)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.foodId").doesNotExist());
    }

    @Test
    void dailyTotalsAndRemainingAreCalculatedByTheBackend() throws Exception {
        String token = registerUserWithProfile();   // calorie target 2380, protein 144
        long rice = foodId(token, "White rice");   // 205 kcal, 4.3 g protein
        logCatalogueFood(token, rice, 2, "2026-12-10");
        logCatalogueFood(token, foodId(token, "Chicken breast"), 1.5, "2026-12-10");   // 247.5 kcal, 46.5 g
        logCatalogueFood(token, rice, 1, "2026-12-11");   // another day: not counted

        mvc.perform(auth(get("/api/nutrition/daily").param("date", "2026-12-10"), token)
                        .header("X-Timezone", "Asia/Kolkata"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.totals.calories").value(657.5))
                .andExpect(jsonPath("$.totals.proteinG").value(55.1))
                .andExpect(jsonPath("$.targets.calories").value(2380))
                .andExpect(jsonPath("$.remaining.calories").value(1722.5));
    }

    @Test
    void historyReturnsEveryDayInTheRange() throws Exception {
        String token = registerUser();
        logCatalogueFood(token, foodId(token, "Banana"), 1, "2026-12-02");

        mvc.perform(auth(get("/api/nutrition/history").param("from", "2026-12-01").param("to", "2026-12-03"), token)
                        .header("X-Timezone", "Asia/Kolkata"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].totals.calories").value(0))
                .andExpect(jsonPath("$[1].totals.calories").value(105.0))
                .andExpect(jsonPath("$[1].entryCount").value(1));

        mvc.perform(auth(get("/api/nutrition/history").param("from", "2026-12-05").param("to", "2026-12-01"), token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void entryCanBeEditedAndDeletedByItsOwner() throws Exception {
        String token = registerUser();
        long banana = foodId(token, "Banana");
        long id = logCatalogueFood(token, banana, 1, "2026-12-02");

        Map<String, Object> edit = new HashMap<>(Map.of("foodId", banana, "mealType", "SNACK", "servings", 2));
        mvc.perform(withJson(auth(put("/api/nutrition/entries/" + id), token), edit))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mealType").value("SNACK"))
                .andExpect(jsonPath("$.calories").value(210.0));

        mvc.perform(auth(delete("/api/nutrition/entries/" + id), token)).andExpect(status().isNoContent());
        mvc.perform(auth(delete("/api/nutrition/entries/" + id), token)).andExpect(status().isNotFound());
    }

    @Test
    void usersCannotTouchEachOthersEntries() throws Exception {
        String owner = registerUser();
        String intruder = registerUser();
        long banana = foodId(owner, "Banana");
        long id = logCatalogueFood(owner, banana, 1, "2026-12-02");

        mvc.perform(withJson(auth(put("/api/nutrition/entries/" + id), intruder),
                        Map.of("foodId", banana, "mealType", "SNACK", "servings", 5)))
                .andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/nutrition/entries/" + id), intruder)).andExpect(status().isNotFound());

        String body = mvc.perform(auth(get("/api/nutrition/daily").param("date", "2026-12-02"), intruder)
                        .header("X-Timezone", "Asia/Kolkata"))
                .andReturn().getResponse().getContentAsString();
        JsonNode day = json.readTree(body);
        org.assertj.core.api.Assertions.assertThat(day.get("entries")).isEmpty();
    }
}
