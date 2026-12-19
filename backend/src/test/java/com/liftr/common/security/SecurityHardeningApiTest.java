package com.liftr.common.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.liftr.support.IntegrationTest;
import com.liftr.user.Role;
import com.liftr.user.User;
import com.liftr.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityHardeningApiTest extends IntegrationTest {

    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;

    private record Login(String token, Long userId, String email) {
    }

    private Login register() throws Exception {
        String email = "sec-" + UUID.randomUUID() + "@test.com";
        String body = mvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Sec User", "email", email, "password", "secret123")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        return new Login(node.get("token").asText(), node.get("user").get("id").asLong(), email);
    }

    @Test
    void changingThePasswordLogsOutOtherDevices() throws Exception {
        Login first = register();
        String second = json.readTree(mvc.perform(withJson(post("/api/auth/login"),
                        Map.of("email", first.email(), "password", "secret123")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("token").asText();

        String kept = json.readTree(mvc.perform(withJson(auth(put("/api/users/change-password"), first.token()),
                        Map.of("currentPassword", "secret123", "newPassword", "newsecret456")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("token").asText();
        // The device that changed the password gets a new token and stays signed in.
        mvc.perform(auth(get("/api/users/me"), kept)).andExpect(status().isOk());

        mvc.perform(auth(get("/api/users/me"), first.token())).andExpect(status().isUnauthorized());
        mvc.perform(auth(get("/api/users/me"), second)).andExpect(status().isUnauthorized());

        String fresh = json.readTree(mvc.perform(withJson(post("/api/auth/login"),
                        Map.of("email", first.email(), "password", "newsecret456")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("token").asText();
        mvc.perform(auth(get("/api/users/me"), fresh)).andExpect(status().isOk());
    }

    @Test
    void tokenWithoutPasswordStampIsRejected() throws Exception {
        Login login = register();
        String old = jwtService.createToken(login.userId(), login.email(), "USER");
        mvc.perform(auth(get("/api/users/me"), old)).andExpect(status().isUnauthorized());
    }

    @Test
    void tokenForADeletedAccountIsRejected() throws Exception {
        Login login = register();
        userRepository.deleteById(login.userId());
        userRepository.flush();
        mvc.perform(auth(get("/api/users/me"), login.token())).andExpect(status().isUnauthorized());
    }

    @Test
    void adminRoleComesFromTheDatabaseNotTheToken() throws Exception {
        Login login = register();
        User user = userRepository.findById(login.userId()).orElseThrow();
        // A token that claims ADMIN for a normal user (as if the role was taken away after login).
        String claimsAdmin = jwtService.createToken(user.getId(), user.getEmail(), "ADMIN",
                JwtService.passwordStamp(user.getPasswordHash()));
        mvc.perform(auth(get("/api/admin/stats"), claimsAdmin)).andExpect(status().isForbidden());

        user.setRole(Role.ADMIN);
        userRepository.flush();
        // The old USER token now works for admin pages, because the role is read fresh.
        mvc.perform(auth(get("/api/admin/stats"), login.token())).andExpect(status().isOk());
    }

    @Test
    void responsesCarrySecurityHeaders() throws Exception {
        var res = mvc.perform(get("/api/auth/does-not-exist")).andReturn().getResponse();
        assertThat(res.getHeader("Content-Security-Policy")).contains("script-src 'self'").contains("frame-ancestors 'none'");
        assertThat(res.getHeader("Strict-Transport-Security")).contains("max-age=31536000");
        assertThat(res.getHeader("Referrer-Policy")).isEqualTo("same-origin");
        assertThat(res.getHeader("X-Content-Type-Options")).isEqualTo("nosniff");
        assertThat(res.getHeader("X-Frame-Options")).isEqualTo("DENY");
        assertThat(res.getHeader("Permissions-Policy")).contains("microphone=()");
    }

    @Test
    void overlongLoginPasswordIsAValidationError() throws Exception {
        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", "a@b.com", "password", "x".repeat(500))))
                .andExpect(status().isBadRequest());
    }
}
