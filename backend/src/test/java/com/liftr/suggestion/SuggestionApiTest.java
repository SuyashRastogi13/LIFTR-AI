package com.liftr.suggestion;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "app.admin-emails=boss@test.com")
class SuggestionApiTest extends IntegrationTest {

    private String register(String email) throws Exception {
        String body = mvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Neha Verma", "email", email, "password", "secret123")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    @Test
    void usersSendAndAdminsReadWithTheSendersEmail() throws Exception {
        String user = register("neha.suggests@test.com");
        String admin = register("boss@test.com");

        mvc.perform(withJson(auth(post("/api/suggestions"), user), Map.of("category", "IDEA", "message", "Please add a step counter")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.message").value("Please add a step counter"));
        mvc.perform(withJson(auth(post("/api/suggestions"), user), Map.of("category", "IDEA", "message", "hi")))
                .andExpect(status().isBadRequest());
        mvc.perform(auth(get("/api/suggestions/mine"), user)).andExpect(jsonPath("$.length()").value(1));

        mvc.perform(auth(get("/api/admin/suggestions"), user)).andExpect(status().isForbidden());
        String list = mvc.perform(auth(get("/api/admin/suggestions"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userEmail").value("neha.suggests@test.com"))
                .andExpect(jsonPath("$[0].category").value("IDEA"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(list).get(0).get("id").asLong();
        mvc.perform(auth(delete("/api/admin/suggestions/" + id), user)).andExpect(status().isForbidden());
        mvc.perform(auth(delete("/api/admin/suggestions/" + id), admin)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/suggestions/mine"), user)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void atMostFiveADay() throws Exception {
        String user = register("lots.of.ideas@test.com");
        for (int i = 0; i < SuggestionService.MAX_PER_DAY; i++) {
            mvc.perform(withJson(auth(post("/api/suggestions"), user), Map.of("category", "OTHER", "message", "Idea number " + i)))
                    .andExpect(status().isCreated());
        }
        mvc.perform(withJson(auth(post("/api/suggestions"), user), Map.of("category", "OTHER", "message", "One more idea")))
                .andExpect(status().isBadRequest());
    }
}
