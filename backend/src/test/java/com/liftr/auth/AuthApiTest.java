package com.liftr.auth;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthApiTest extends IntegrationTest {

    @Test
    void registerReturnsTokenAndNeverThePassword() throws Exception {
        mvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Asha", "email", "asha-reg@test.com", "password", "secret123")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("asha-reg@test.com"))
                .andExpect(jsonPath("$.user.profileCompleted").value(false))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
    }

    @Test
    void registerWithTakenEmailIs409() throws Exception {
        var body = Map.of("fullName", "Asha", "email", "asha-dup@test.com", "password", "secret123");
        mvc.perform(withJson(post("/api/auth/register"), body)).andExpect(status().isCreated());
        mvc.perform(withJson(post("/api/auth/register"), body)).andExpect(status().isConflict());
    }

    @Test
    void registerValidatesInput() throws Exception {
        mvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "", "email", "not-an-email", "password", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").exists())
                .andExpect(jsonPath("$.fields.password").exists())
                .andExpect(jsonPath("$.fields.fullName").exists());
    }

    @Test
    void loginWorksWithRightPasswordOnly() throws Exception {
        mvc.perform(withJson(post("/api/auth/register"),
                Map.of("fullName", "Ravi", "email", "ravi@test.com", "password", "secret123")));

        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", "RAVI@test.com", "password", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", "ravi@test.com", "password", "wrong1234")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void protectedEndpointNeedsAValidToken() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/api/users/me"), "bad.token.value")).andExpect(status().isUnauthorized());

        String token = registerUser();
        mvc.perform(auth(get("/api/users/me"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Test User"));
    }

    @Test
    void rememberMeKeepsYouSignedInFor30Days() throws Exception {
        mvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Meera", "email", "meera@test.com", "password", "secret123")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.expiresInSeconds").value(86400));

        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", "meera@test.com", "password", "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresInSeconds").value(86400));

        String body = mvc.perform(withJson(post("/api/auth/login"),
                        Map.of("email", "meera@test.com", "password", "secret123", "rememberMe", true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresInSeconds").value(30L * 86400))
                .andReturn().getResponse().getContentAsString();
        String token = json.readTree(body).get("token").asText();

        // The token works, and a password change on this device keeps the 30-day choice.
        mvc.perform(auth(get("/api/users/me"), token)).andExpect(status().isOk());
        mvc.perform(withJson(auth(put("/api/users/change-password"), token),
                        Map.of("currentPassword", "secret123", "newPassword", "newsecret456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expiresInSeconds").value(30L * 86400));
    }

    @Test
    void changePasswordRequiresTheCurrentPassword() throws Exception {
        String token = registerUser();

        mvc.perform(withJson(auth(put("/api/users/change-password"), token),
                        Map.of("currentPassword", "wrong1234", "newPassword", "newsecret456")))
                .andExpect(status().isBadRequest());

        mvc.perform(withJson(auth(put("/api/users/change-password"), token),
                        Map.of("currentPassword", "secret123", "newPassword", "newsecret456")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void healthCheckIsPublic() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void repeatedWrongPasswordsAreBlockedForAWhile() throws Exception {
        String email = "brute-" + java.util.UUID.randomUUID() + "@test.com";
        mvc.perform(withJson(post("/api/auth/register"),
                java.util.Map.of("fullName", "B", "email", email, "password", "secret123"))).andExpect(status().isCreated());
        for (int i = 0; i < 5; i++) {
            mvc.perform(withJson(post("/api/auth/login"), java.util.Map.of("email", email, "password", "wrong123")))
                    .andExpect(status().isUnauthorized());
        }
        // Even the right password is refused now, so guessing can't continue.
        mvc.perform(withJson(post("/api/auth/login"), java.util.Map.of("email", email, "password", "secret123")))
                .andExpect(status().isTooManyRequests());
    }
}
