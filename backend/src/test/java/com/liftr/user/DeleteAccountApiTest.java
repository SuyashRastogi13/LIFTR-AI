package com.liftr.user;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DeleteAccountApiTest extends IntegrationTest {

    @Autowired JdbcTemplate jdbc;

    @Test
    void deletingNeedsThePasswordAndRemovesEverything() throws Exception {
        String token = registerUserWithProfile();
        String other = registerUserWithProfile();
        mvc.perform(withJson(auth(post("/api/hydration/entries"), token), Map.of("amountMl", 500))).andExpect(status().isCreated());
        mvc.perform(withJson(auth(post("/api/hydration/entries"), other), Map.of("amountMl", 300))).andExpect(status().isCreated());
        long before = jdbc.queryForObject("SELECT count(*) FROM water_entries", Long.class);

        mvc.perform(withJson(auth(delete("/api/users/me"), token), Map.of("password", "wrong-one"))).andExpect(status().isBadRequest());
        mvc.perform(withJson(auth(delete("/api/users/me"), token), Map.of("password", "secret123"))).andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM water_entries", Long.class)).isEqualTo(before - 1);
        mvc.perform(auth(get("/api/users/me"), token)).andExpect(result ->
                assertThat(result.getResponse().getStatus()).isIn(401, 404));
        mvc.perform(auth(get("/api/users/me"), other)).andExpect(status().isOk());
        mvc.perform(withJson(delete("/api/users/me"), Map.of("password", "secret123"))).andExpect(status().isUnauthorized());
    }
}
