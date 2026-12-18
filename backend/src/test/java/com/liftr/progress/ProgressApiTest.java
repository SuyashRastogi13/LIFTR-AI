package com.liftr.progress;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProgressApiTest extends IntegrationTest {

    private final LocalDate today = LocalDate.now(ZoneOffset.UTC);

    private long addEntry(String token, LocalDate date, double weight, Double waist) throws Exception {
        Map<String, Object> body = waist == null
                ? Map.of("entryDate", date.toString(), "weightKg", weight)
                : Map.of("entryDate", date.toString(), "weightKg", weight, "waistCm", waist);
        String res = mvc.perform(withJson(auth(post("/api/progress"), token), body))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(res).get("id").asLong();
    }

    @Test
    void historySummarisesTheChosenWindow() throws Exception {
        String token = registerUser();
        addEntry(token, today.minusDays(40), 84.0, 92.0);
        addEntry(token, today.minusDays(20), 82.5, 90.0);
        addEntry(token, today.minusDays(2), 81.0, 88.5);

        mvc.perform(auth(get("/api/progress/history").param("range", "MONTH"), token).header("X-Timezone", "UTC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.summary.startWeightKg").value(82.5))
                .andExpect(jsonPath("$.summary.latestWeightKg").value(81.0))
                .andExpect(jsonPath("$.summary.weightChangeKg").value(-1.5))
                .andExpect(jsonPath("$.summary.waistChangeCm").value(-1.5))
                .andExpect(jsonPath("$.summary.note").isNotEmpty());

        mvc.perform(auth(get("/api/progress/history").param("range", "ALL"), token))
                .andExpect(jsonPath("$.entries.length()").value(3))
                .andExpect(jsonPath("$.summary.weightChangeKg").value(-3.0));
    }

    @Test
    void oneEntryPerDate() throws Exception {
        String token = registerUser();
        addEntry(token, today, 80.0, null);
        mvc.perform(withJson(auth(post("/api/progress"), token), Map.of("entryDate", today.toString(), "weightKg", 79)))
                .andExpect(status().isConflict());
    }

    @Test
    void newestEntryUpdatesProfileWeight() throws Exception {
        String token = registerUserWithProfile();   // profile weight 80
        addEntry(token, today.minusDays(1), 78.4, null);
        addEntry(token, today.minusDays(10), 79.9, null);   // older: doesn't override the newest

        mvc.perform(auth(get("/api/users/profile"), token)).andExpect(jsonPath("$.weightKg").value(78.4));
    }

    @Test
    void entriesAreEditableOnlyByTheirOwner() throws Exception {
        String owner = registerUser();
        String other = registerUser();
        long id = addEntry(owner, today, 80.0, null);
        var edit = Map.of("entryDate", today.toString(), "weightKg", 79.5);

        mvc.perform(withJson(auth(put("/api/progress/" + id), other), edit)).andExpect(status().isNotFound());
        mvc.perform(withJson(auth(put("/api/progress/" + id), owner), edit))
                .andExpect(status().isOk()).andExpect(jsonPath("$.weightKg").value(79.5));
        mvc.perform(auth(delete("/api/progress/" + id), other)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/progress/" + id), owner)).andExpect(status().isNoContent());
        mvc.perform(withJson(auth(post("/api/progress"), owner), Map.of("entryDate", today.toString(), "weightKg", 400)))
                .andExpect(status().isBadRequest());
    }
}
