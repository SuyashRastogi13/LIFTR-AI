package com.liftr.progress;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CompareApiTest extends IntegrationTest {

    @Test
    void comparesTwoPeriods() throws Exception {
        String token = registerUserWithProfile();
        LocalDate today = LocalDate.now();
        mvc.perform(withJson(auth(post("/api/progress"), token), Map.of("entryDate", today.minusDays(20).toString(), "weightKg", 81)))
                .andExpect(status().isCreated());
        mvc.perform(withJson(auth(post("/api/progress"), token), Map.of("entryDate", today.minusDays(2).toString(), "weightKg", 79.5)))
                .andExpect(status().isCreated());

        mvc.perform(auth(get("/api/progress/compare"), token)
                        .param("aFrom", today.minusDays(27).toString()).param("aTo", today.minusDays(14).toString())
                        .param("bFrom", today.minusDays(13).toString()).param("bTo", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.a.days").value(14))
                .andExpect(jsonPath("$.a.avgWeightKg").value(81.0))
                .andExpect(jsonPath("$.b.endWeightKg").value(79.5))
                .andExpect(jsonPath("$.b.avgCalories").doesNotExist());
    }

    @Test
    void rejectsBackwardsPeriods() throws Exception {
        String token = registerUserWithProfile();
        mvc.perform(auth(get("/api/progress/compare"), token)
                        .param("aFrom", "2026-12-10").param("aTo", "2026-12-01")
                        .param("bFrom", "2026-12-01").param("bTo", "2026-12-10"))
                .andExpect(status().isBadRequest());
    }
}
