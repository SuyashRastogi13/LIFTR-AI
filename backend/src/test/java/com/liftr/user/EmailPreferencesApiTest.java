package com.liftr.user;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.URI;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EmailPreferencesApiTest extends IntegrationTest {

    @Autowired EmailPreferenceService emailPreferences;

    private long myId(String token) throws Exception {
        String body = mvc.perform(auth(get("/api/users/me"), token)).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    @Test
    void unsubscribeLinkTurnsEmailsOffWithoutLoginButOnlyWithAValidSignature() throws Exception {
        String token = registerUserWithProfile();
        String other = registerUserWithProfile();
        long id = myId(token);
        mvc.perform(withJson(auth(put("/api/users/me/monthly-export"), token), Map.of("enabled", true))).andExpect(status().isOk());
        mvc.perform(auth(get("/api/users/me"), token)).andExpect(jsonPath("$.emailUpdates").value(true));

        // Someone else's signature, or a made-up one, doesn't work.
        String otherLink = emailPreferences.unsubscribeLink(myId(other));
        String otherSig = otherLink.substring(otherLink.indexOf("&t=") + 3);
        mvc.perform(withJson(post("/api/email/unsubscribe"), Map.of("u", id, "t", otherSig))).andExpect(status().isBadRequest());
        mvc.perform(withJson(post("/api/email/unsubscribe"), Map.of("u", id, "t", "x".repeat(32)))).andExpect(status().isBadRequest());

        String link = emailPreferences.unsubscribeLink(id);
        assertThat(URI.create(link).getPath()).isEqualTo("/unsubscribe");
        String sig = link.substring(link.indexOf("&t=") + 3);
        mvc.perform(withJson(post("/api/email/unsubscribe"), Map.of("u", id, "t", sig))).andExpect(status().isNoContent());
        mvc.perform(auth(get("/api/users/me"), token))
                .andExpect(jsonPath("$.emailUpdates").value(false))
                .andExpect(jsonPath("$.monthlyExport").value(false));
        mvc.perform(auth(get("/api/users/me"), other)).andExpect(jsonPath("$.emailUpdates").value(true));
    }

    @Test
    void settingsSwitchTurnsEmailsBackOn() throws Exception {
        String token = registerUserWithProfile();
        mvc.perform(withJson(auth(put("/api/users/me/email-updates"), token), Map.of("enabled", false)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emailUpdates").value(false));
        mvc.perform(withJson(auth(put("/api/users/me/email-updates"), token), Map.of("enabled", true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.emailUpdates").value(true));
        mvc.perform(withJson(put("/api/users/me/email-updates"), Map.of("enabled", false))).andExpect(status().isUnauthorized());
    }

    @Test
    void monthSoFarSummaryDownloads() throws Exception {
        String token = registerUserWithProfile();
        byte[] pdf = mvc.perform(auth(get("/api/export/pdf/month"), token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        mvc.perform(get("/api/export/pdf/month")).andExpect(status().isUnauthorized());
    }
}
