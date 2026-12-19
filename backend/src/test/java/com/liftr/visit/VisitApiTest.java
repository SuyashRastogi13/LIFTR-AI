package com.liftr.visit;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "app.admin-emails=stats.boss@test.com")
class VisitApiTest extends IntegrationTest {

    private static final String CHROME = "Mozilla/5.0 (Windows NT 10.0) Chrome/140.0 Safari/537.36";

    private void visit(String path, String ip, String ua) throws Exception {
        mvc.perform(withJson(post("/api/public/visit"), Map.of("path", path))
                        .header("User-Agent", ua).header("X-Forwarded-For", ip))
                .andExpect(status().isNoContent());
    }

    @Test
    void countsViewsAndDailyVisitorsForAdminsOnly() throws Exception {
        String before = mvc.perform(auth(get("/api/admin/visits"), adminToken())).andReturn().getResponse().getContentAsString();
        long views = json.readTree(before).get("viewsToday").asLong(), visitors = json.readTree(before).get("visitorsToday").asLong();

        visit("/", "203.0.113.7", CHROME);
        visit("/s/AbCdEf1234?ref=x", "203.0.113.7", CHROME);
        visit("/login", "198.51.100.9", CHROME);
        visit("/", "198.51.100.10", "WhatsApp/2.23 facebookexternalhit"); // link preview bot: not counted

        String admin = adminToken();
        String body = mvc.perform(auth(get("/api/admin/visits?days=7"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daily.length()").value(7))
                .andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(body).get("viewsToday").asLong()).isEqualTo(views + 3);
        assertThat(json.readTree(body).get("visitorsToday").asLong()).isEqualTo(visitors + 2);
        assertThat(body).contains("\"path\":\"/s\"").doesNotContain("AbCdEf1234");

        mvc.perform(auth(get("/api/admin/visits"), registerUser())).andExpect(status().isForbidden());
    }

    @Test
    void pathsAreTrimmedToTheFirstPart() {
        assertThat(VisitService.normalise("/reset-password?token=secret")).isEqualTo("/reset-password");
        assertThat(VisitService.normalise("/s/abc")).isEqualTo("/s");
        assertThat(VisitService.normalise("/")).isEqualTo("/");
        assertThat(VisitService.normalise("https://evil.example")).isNull();
        assertThat(VisitService.normalise("/<script>")).isNull();
    }

    private String adminToken() throws Exception {
        String body = mvc.perform(withJson(post("/api/auth/register"),
                        Map.of("fullName", "Stats Boss", "email", "stats.boss@test.com", "password", "secret123")))
                .andReturn().getResponse().getContentAsString();
        if (!body.contains("token")) {
            body = mvc.perform(withJson(post("/api/auth/login"), Map.of("email", "stats.boss@test.com", "password", "secret123")))
                    .andReturn().getResponse().getContentAsString();
        }
        return json.readTree(body).get("token").asText();
    }
}
