package com.liftr.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base class for API tests. Starts the whole app against the local PostgreSQL
 * (docker compose up -d) and calls endpoints through MockMvc.
 * @Transactional rolls back every test's data afterwards, so tests don't affect each other.
 */
@SpringBootTest(properties = {
        // Every test signs up from the same address; keep the per-IP limits out of the way.
        "app.rate-limit.register-per-hour=100000",
        "app.rate-limit.login-per-15-min=100000",
        "app.rate-limit.password-reset-per-hour=100000",
        "app.rate-limit.guests-per-hour=100000"})
@AutoConfigureMockMvc
@Transactional
public abstract class IntegrationTest {

    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;

    protected String toJson(Object body) throws Exception {
        return json.writeValueAsString(body);
    }

    protected MockHttpServletRequestBuilder withJson(MockHttpServletRequestBuilder req, Object body) throws Exception {
        return req.contentType(MediaType.APPLICATION_JSON).content(toJson(body));
    }

    protected MockHttpServletRequestBuilder auth(MockHttpServletRequestBuilder req, String token) {
        return req.header("Authorization", "Bearer " + token);
    }

    /** Registers a fresh user and returns their JWT. */
    protected String registerUser() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@test.com";
        String body = mvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Test User", "email", email, "password", "secret123")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        return node.get("token").asText();
    }

    /** Registers a user and completes their profile (80 kg, 180 cm, 25 y, male, moderately active, weight loss). */
    protected String registerUserWithProfile() throws Exception {
        String token = registerUser();
        mvc.perform(withJson(auth(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/profile"), token),
                        Map.of("fullName", "Test User", "age", 25, "heightCm", 180, "weightKg", 80, "sex", "MALE",
                                "goal", "WEIGHT_LOSS", "activityLevel", "MODERATELY_ACTIVE", "experience", "BEGINNER",
                                "workoutDays", 4)))
                .andExpect(status().isOk());
        return token;
    }
}
