package com.liftr.auth;

import com.liftr.support.IntegrationTest;
import com.liftr.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GuestApiTest extends IntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired GuestService guestService;

    private String startGuest() throws Exception {
        String body = mvc.perform(post("/api/auth/guest").header("X-Timezone", "Asia/Kolkata"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.guest").value(true))
                .andExpect(jsonPath("$.user.profileCompleted").value(true))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    @Test
    void guestGetsSampleDataAndCannotEmailPublishOrChangePassword() throws Exception {
        String guest = startGuest();
        mvc.perform(auth(get("/api/workouts"), guest)).andExpect(jsonPath("$.totalItems").value(7));
        mvc.perform(auth(get("/api/achievements"), guest)).andExpect(jsonPath("$.level").value(org.hamcrest.Matchers.greaterThan(1)));
        mvc.perform(auth(get("/api/dashboard/summary"), guest)).andExpect(status().isOk());

        mvc.perform(withJson(auth(post("/api/shares"), guest), Map.of("showName", true)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Save your account")));
        mvc.perform(withJson(auth(post("/api/suggestions"), guest), Map.of("category", "IDEA", "message", "Nice app, add more")))
                .andExpect(status().isForbidden());
        mvc.perform(withJson(auth(put("/api/users/me/monthly-export"), guest), Map.of("enabled", true)))
                .andExpect(status().isForbidden());
        mvc.perform(withJson(auth(put("/api/users/change-password"), guest), Map.of("currentPassword", "x", "newPassword", "secret999")))
                .andExpect(status().isForbidden());
        mvc.perform(auth(get("/api/ai/status"), guest)).andExpect(jsonPath("$.requestsPerHour").value(5));
    }

    @Test
    void guestCanSaveTheAccountAndKeepTheData() throws Exception {
        String guest = startGuest();
        String body = mvc.perform(withJson(auth(post("/api/users/me/claim"), guest),
                        Map.of("fullName", "Aarav Gupta", "email", "aarav.saved@test.com", "password", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.guest").value(false))
                .andExpect(jsonPath("$.user.email").value("aarav.saved@test.com"))
                .andReturn().getResponse().getContentAsString();
        String saved = json.readTree(body).get("token").asText();
        mvc.perform(auth(get("/api/workouts"), saved)).andExpect(jsonPath("$.totalItems").value(7));
        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", "aarav.saved@test.com", "password", "secret123")))
                .andExpect(status().isOk());
        // Only guests can be saved, and only once
        mvc.perform(withJson(auth(post("/api/users/me/claim"), saved),
                        Map.of("fullName", "Aarav", "email", "other@test.com", "password", "secret123")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void leavingOrExpiringDeletesTheGuest() throws Exception {
        String guest = startGuest();
        mvc.perform(auth(delete("/api/users/me/guest"), guest)).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/users/me"), guest)).andExpect(status().isUnauthorized());

        String other = startGuest();
        long id = json.readTree(mvc.perform(auth(get("/api/users/me"), other)).andReturn().getResponse().getContentAsString()).get("id").asLong();
        userRepository.findById(id).orElseThrow().setGuestExpiresAt(Instant.now().minusSeconds(5));
        userRepository.flush();
        guestService.deleteExpired();
        assertThat(userRepository.findById(id)).isEmpty();
    }

    @Test
    void realAccountsCannotUseLeaveGuestMode() throws Exception {
        String user = registerUser();
        mvc.perform(auth(delete("/api/users/me/guest"), user)).andExpect(status().isBadRequest());
    }
}
