package com.liftr.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Roles: only admins reach /api/admin, and the first admin comes from ADMIN_EMAILS. */
@TestPropertySource(properties = "app.admin-emails=boss@test.com")
class AdminApiTest extends IntegrationTest {

    private String register(String email) throws Exception {
        String body = mvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Boss", "email", email, "password", "secret123")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("token").asText();
    }

    @Test
    void normalUsersAreForbidden() throws Exception {
        String token = registerUser();
        mvc.perform(auth(get("/api/admin/stats"), token)).andExpect(status().isForbidden());
        mvc.perform(withJson(auth(post("/api/admin/foods"), token), food("Hack food"))).andExpect(status().isForbidden());
    }

    @Test
    void listedEmailBecomesAdminAndCanManageFoods() throws Exception {
        String admin = register("Boss@Test.com");
        mvc.perform(auth(get("/api/users/me"), admin)).andExpect(jsonPath("$.role").value("ADMIN"));
        mvc.perform(auth(get("/api/admin/stats"), admin)).andExpect(status().isOk()).andExpect(jsonPath("$.admins").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        String created = mvc.perform(withJson(auth(post("/api/admin/foods"), admin), food("Test sattu drink")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();
        mvc.perform(withJson(auth(post("/api/admin/foods"), admin), food("test SATTU drink"))).andExpect(status().isConflict());

        String user = registerUser();
        mvc.perform(auth(get("/api/foods").param("query", "sattu drink"), user))
                .andExpect(jsonPath("$[0].name").value("Test sattu drink"));

        mvc.perform(auth(delete("/api/admin/foods/" + id), admin)).andExpect(status().isNoContent());
    }

    @Test
    void adminCanPromoteOthersButNotChangeThemselves() throws Exception {
        String admin = register("boss@test.com");
        String userToken = registerUser();
        JsonNode me = json.readTree(mvc.perform(auth(get("/api/users/me"), userToken)).andReturn().getResponse().getContentAsString());
        long userId = me.get("id").asLong();
        JsonNode adminMe = json.readTree(mvc.perform(auth(get("/api/users/me"), admin)).andReturn().getResponse().getContentAsString());

        mvc.perform(withJson(auth(put("/api/admin/users/" + adminMe.get("id").asLong() + "/role"), admin), Map.of("role", "USER")))
                .andExpect(status().isBadRequest());
        mvc.perform(withJson(auth(put("/api/admin/users/" + userId + "/role"), admin), Map.of("role", "ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));

        // The old token still says USER, so the filter blocks it until they log in again.
        mvc.perform(auth(get("/api/admin/stats"), userToken)).andExpect(status().isForbidden());
        assertThat(userId).isPositive();
    }

    private static Map<String, Object> food(String name) {
        return Map.of("name", name, "servingDesc", "1 glass (250 ml)", "calories", 150, "proteinG", 8,
                "carbsG", 22, "fatG", 3);
    }
}
