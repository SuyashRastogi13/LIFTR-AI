package com.liftr.plan;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PlanApiTest extends IntegrationTest {

    /** Turns a template (response shape) into a create request: days -> exerciseId/sets/reps/rest. */
    private ObjectNode templateAsRequest(String token, int index, boolean active) throws Exception {
        String body = mvc.perform(auth(get("/api/workout-plans/templates"), token))
                .andReturn().getResponse().getContentAsString();
        ObjectNode t = (ObjectNode) json.readTree(body).get(index);
        t.remove("id");
        t.put("active", active);
        return t;
    }

    private long savePlan(String token, Object request) throws Exception {
        String body = mvc.perform(withJson(auth(post("/api/workout-plans"), token), request))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    @Test
    void threeTemplatesAreAvailable() throws Exception {
        String token = registerUser();
        mvc.perform(auth(get("/api/workout-plans/templates"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("Beginner full body"))
                .andExpect(jsonPath("$[0].days.length()").value(3))
                .andExpect(jsonPath("$[1].days.length()").value(4))
                .andExpect(jsonPath("$[2].name").value("Push / pull / legs"));
    }

    @Test
    void templateCanBeSavedAndOnlyOnePlanIsActive() throws Exception {
        String token = registerUser();
        long first = savePlan(token, templateAsRequest(token, 0, true));
        long second = savePlan(token, templateAsRequest(token, 1, true));

        mvc.perform(auth(get("/api/workout-plans"), token))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[1].active").value(false))
                .andExpect(jsonPath("$[0].trainingDays").value(4));

        mvc.perform(auth(get("/api/workout-plans/" + first), token))
                .andExpect(jsonPath("$.source").value("TEMPLATE"))
                .andExpect(jsonPath("$.days[0].dayOfWeek").value("MONDAY"))
                .andExpect(jsonPath("$.days[0].exercises[0].exerciseName").value("Goblet squat"));
    }

    @Test
    void completingADayLogsAWorkout() throws Exception {
        String token = registerUser();
        long plan = savePlan(token, templateAsRequest(token, 0, true));

        mvc.perform(auth(post("/api/workout-plans/" + plan + "/complete")
                        .param("day", "MONDAY").param("date", "2026-12-14"), token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Beginner full body (Monday)"))
                .andExpect(jsonPath("$.planId").value(plan))
                .andExpect(jsonPath("$.exercises.length()").value(5))
                .andExpect(jsonPath("$.exercises[0].reps").value(8));

        mvc.perform(auth(post("/api/workout-plans/" + plan + "/complete").param("day", "SUNDAY"), token))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(get("/api/workouts"), token)).andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test
    void planValidationRejectsBadInput() throws Exception {
        String token = registerUser();
        ObjectNode plan = templateAsRequest(token, 0, false);
        JsonNode firstDay = plan.get("days").get(0);
        ((ObjectNode) firstDay.get("exercises").get(0)).put("reps", "12-8");
        mvc.perform(withJson(auth(post("/api/workout-plans"), token), plan)).andExpect(status().isBadRequest());

        ((ObjectNode) firstDay.get("exercises").get(0)).put("reps", "lots");
        mvc.perform(withJson(auth(post("/api/workout-plans"), token), plan)).andExpect(status().isBadRequest());

        Map<String, Object> duplicateDays = Map.of("name", "Dup", "days", List.of(
                Map.of("dayOfWeek", "MONDAY", "exercises", List.of(Map.of("exerciseId", 1, "sets", 3, "reps", "10"))),
                Map.of("dayOfWeek", "MONDAY", "exercises", List.of(Map.of("exerciseId", 1, "sets", 3, "reps", "10")))));
        mvc.perform(withJson(auth(post("/api/workout-plans"), token), duplicateDays)).andExpect(status().isBadRequest());
    }

    @Test
    void planCanBeEditedAndDeletedOnlyByItsOwner() throws Exception {
        String owner = registerUser();
        String intruder = registerUser();
        long plan = savePlan(owner, templateAsRequest(owner, 2, false));

        ObjectNode edit = templateAsRequest(owner, 2, false);
        edit.put("name", "My PPL");
        mvc.perform(withJson(auth(put("/api/workout-plans/" + plan), intruder), edit)).andExpect(status().isNotFound());
        mvc.perform(auth(post("/api/workout-plans/" + plan + "/complete").param("day", "MONDAY"), intruder))
                .andExpect(status().isNotFound());
        mvc.perform(withJson(auth(put("/api/workout-plans/" + plan), owner), edit))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("My PPL"));

        mvc.perform(auth(delete("/api/workout-plans/" + plan), intruder)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/workout-plans/" + plan), owner)).andExpect(status().isNoContent());
    }
}
