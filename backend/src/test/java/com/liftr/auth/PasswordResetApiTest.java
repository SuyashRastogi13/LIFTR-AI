package com.liftr.auth;

import com.liftr.common.mail.MailSender;
import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PasswordResetApiTest extends IntegrationTest {

    @MockitoBean MailSender mailSender;
    @org.springframework.beans.factory.annotation.Autowired WelcomeEmailService welcomeEmail;

    private void register(String email) throws Exception {
        mvc.perform(withJson(post("/api/auth/register"),
                Map.of("fullName", "Riya", "email", email, "password", "secret123"))).andExpect(status().isCreated());
    }

    private String requestAndCaptureToken(String email) throws Exception {
        mvc.perform(withJson(post("/api/auth/forgot-password"), Map.of("email", email))).andExpect(status().isAccepted());
        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        // The email goes out on a background thread, so wait for it briefly.
        verify(mailSender, timeout(3000).atLeastOnce()).send(eq(email), anyString(), eq("Reset your LIFTR AI password"), text.capture(), anyString());
        Matcher m = Pattern.compile("token=([A-Za-z0-9_-]+)").matcher(text.getValue());
        assertThat(m.find()).isTrue();
        return m.group(1);
    }

    @Test
    void resetLinkChangesThePasswordOnce() throws Exception {
        register("riya-reset@test.com");
        String token = requestAndCaptureToken("riya-reset@test.com");

        mvc.perform(withJson(post("/api/auth/reset-password"), Map.of("token", token, "password", "newpass42")))
                .andExpect(status().isNoContent());
        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", "riya-reset@test.com", "password", "secret123")))
                .andExpect(status().isUnauthorized());
        mvc.perform(withJson(post("/api/auth/login"), Map.of("email", "riya-reset@test.com", "password", "newpass42")))
                .andExpect(status().isOk());
        // The same link can't be used again.
        mvc.perform(withJson(post("/api/auth/reset-password"), Map.of("token", token, "password", "another42")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownEmailGetsTheSameAnswerAndNoEmail() throws Exception {
        mvc.perform(withJson(post("/api/auth/forgot-password"), Map.of("email", "nobody-here@test.com")))
                .andExpect(status().isAccepted());
        verify(mailSender, after(300).never()).send(any(), any(), eq("Reset your LIFTR AI password"), any(), any());
    }

    @Test
    void badTokenAndWeakPasswordAreRejected() throws Exception {
        mvc.perform(withJson(post("/api/auth/reset-password"), Map.of("token", "made-up", "password", "newpass42")))
                .andExpect(status().isBadRequest());
        register("riya-weak@test.com");
        String token = requestAndCaptureToken("riya-weak@test.com");
        mvc.perform(withJson(post("/api/auth/reset-password"), Map.of("token", token, "password", "short")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void atMostThreeLinksPerHour() throws Exception {
        register("riya-limit@test.com");
        for (int i = 0; i < 5; i++) {
            mvc.perform(withJson(post("/api/auth/forgot-password"), Map.of("email", "riya-limit@test.com")))
                    .andExpect(status().isAccepted());
        }
        verify(mailSender, after(1000).times(3)).send(eq("riya-limit@test.com"), any(), eq("Reset your LIFTR AI password"), any(), any());
    }

    @Test
    void welcomeEmailHasAPlainLink() {
        // Sign-up sends it after the account is committed; tests roll back, so call it directly here.
        welcomeEmail.send(42L, "welcome-me@test.com", "Riya Sharma");
        ArgumentCaptor<String> html = ArgumentCaptor.forClass(String.class);
        verify(mailSender).send(eq("welcome-me@test.com"), anyString(), eq("Welcome to LIFTR AI"), anyString(), html.capture());
        assertThat(html.getValue()).contains("Hi Riya").contains("/dashboard").contains("/unsubscribe?u=42&amp;t=").doesNotContain("<a ");
    }
}
