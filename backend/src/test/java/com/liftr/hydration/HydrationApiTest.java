package com.liftr.hydration;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class HydrationApiTest extends IntegrationTest {

    private long addWater(String token, int ml, String at) throws Exception {
        String body = mvc.perform(withJson(auth(post("/api/hydration/entries"), token),
                        Map.of("amountMl", ml, "consumedAt", at)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    @Test
    void dailyTotalGoalAndRemaining() throws Exception {
        String token = registerUser();   // no profile: default goal 2500 ml
        addWater(token, 250, "2026-12-10T03:00:00Z");
        addWater(token, 500, "2026-12-10T08:00:00Z");
        addWater(token, 150, "2026-12-09T08:00:00Z");   // other day

        mvc.perform(auth(get("/api/hydration/daily").param("date", "2026-12-10"), token).header("X-Timezone", "Asia/Kolkata"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalMl").value(750))
                .andExpect(jsonPath("$.goalMl").value(2500))
                .andExpect(jsonPath("$.remainingMl").value(1750))
                .andExpect(jsonPath("$.percent").value(30))
                .andExpect(jsonPath("$.entries.length()").value(2));
    }

    @Test
    void goalCanBeChangedOnceThereIsAProfile() throws Exception {
        String noProfile = registerUser();
        mvc.perform(withJson(auth(put("/api/hydration/goal"), noProfile), Map.of("goalMl", 3000)))
                .andExpect(status().isNotFound());

        String token = registerUserWithProfile();
        mvc.perform(withJson(auth(put("/api/hydration/goal"), token), Map.of("goalMl", 3000)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.goalMl").value(3000));
        mvc.perform(withJson(auth(put("/api/hydration/goal"), token), Map.of("goalMl", 20000)))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(get("/api/hydration/daily"), token)).andExpect(jsonPath("$.goalMl").value(3000));
    }

    @Test
    void amountsAreValidatedAndMistakesCanBeRemoved() throws Exception {
        String token = registerUser();
        mvc.perform(withJson(auth(post("/api/hydration/entries"), token), Map.of("amountMl", 5)))
                .andExpect(status().isBadRequest());
        mvc.perform(withJson(auth(post("/api/hydration/entries"), token), Map.of("amountMl", 9000)))
                .andExpect(status().isBadRequest());

        long id = addWater(token, 250, "2026-12-10T03:00:00Z");
        String other = registerUser();
        mvc.perform(auth(delete("/api/hydration/entries/" + id), other)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/hydration/entries/" + id), token)).andExpect(status().isNoContent());
    }

    @Test
    void historyHasOneRowPerDay() throws Exception {
        String token = registerUser();
        addWater(token, 250, "2026-12-02T05:00:00Z");
        addWater(token, 250, "2026-12-02T06:00:00Z");
        mvc.perform(auth(get("/api/hydration/history").param("from", "2026-12-01").param("to", "2026-12-07"), token)
                        .header("X-Timezone", "UTC"))
                .andExpect(jsonPath("$.length()").value(7))
                .andExpect(jsonPath("$[1].totalMl").value(500))
                .andExpect(jsonPath("$[0].totalMl").value(0));
    }

    @Test
    void suggestsAGoalFromBodyWeightAndCreatine() throws Exception {
        String token = registerUserWithProfile(); // 80 kg
        mvc.perform(auth(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/hydration/goal-suggestion"), token))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.suggestedMl").value(2800))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.takesCreatine").value(false));
        mvc.perform(withJson(auth(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/hydration/creatine"), token),
                        java.util.Map.of("takesCreatine", true)))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.creatineExtraMl").value(750))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.suggestedMl").value(3550))
                // The goal itself only changes when the user saves it.
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.currentGoalMl").value(2500));
    }
}
