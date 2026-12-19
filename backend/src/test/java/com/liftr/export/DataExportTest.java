package com.liftr.export;

import com.liftr.common.mail.MailSender;
import com.liftr.support.IntegrationTest;
import com.liftr.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DataExportTest extends IntegrationTest {

    @MockitoBean MailSender mailSender;
    @Autowired UserRepository userRepository;
    @Autowired DataExportService exportService;
    @Autowired JdbcTemplate jdbc;
    @Autowired Clock clock;
    @Autowired com.liftr.user.EmailPreferenceService emailPreferences;

    private String userWithData() throws Exception {
        String token = registerUserWithProfile();
        mvc.perform(withJson(auth(post("/api/hydration/entries"), token), Map.of("amountMl", 500))).andExpect(status().isCreated());
        return token;
    }

    @Test
    void downloadIsAPdfAndNeedsLogin() throws Exception {
        String token = userWithData();
        byte[] pdf = mvc.perform(auth(get("/api/export/pdf"), token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
        assertThat(pdf.length).isGreaterThan(1500);
        mvc.perform(get("/api/export/pdf")).andExpect(status().isUnauthorized());
    }

    private DataExportJob job() {
        return new DataExportJob(userRepository, exportService, mailSender, emailPreferences, jdbc, clock, true, "https://example.test");
    }

    @Test
    void sendsOnTheLastDayFrom8pmAndCatchesUpOnTheFirstTwoDays() {
        assertThat(DataExportJob.dueMonth(LocalDateTime.of(2027, 1, 31, 19, 59))).isEmpty();
        assertThat(DataExportJob.dueMonth(LocalDateTime.of(2027, 1, 31, 20, 0))).contains(YearMonth.of(2027, 1));
        assertThat(DataExportJob.dueMonth(LocalDateTime.of(2027, 2, 28, 21, 0))).contains(YearMonth.of(2027, 2));
        assertThat(DataExportJob.dueMonth(LocalDateTime.of(2027, 2, 2, 9, 0))).contains(YearMonth.of(2027, 1));
        assertThat(DataExportJob.dueMonth(LocalDateTime.of(2027, 2, 3, 9, 0))).isEmpty();
        assertThat(DataExportJob.dueMonth(LocalDateTime.of(2027, 1, 15, 22, 0))).isEmpty();
    }

    @Test
    void onlyUsersWhoSaidYesGetItAndOnlyOncePerMonth() throws Exception {
        String yes = userWithData();
        String no = userWithData();
        String notAsked = userWithData();
        mvc.perform(get("/api/users/me").header("Authorization", "Bearer " + notAsked))
                .andExpect(jsonPath("$.monthlyExport").doesNotExist());
        mvc.perform(withJson(auth(put("/api/users/me/monthly-export"), yes), Map.of("enabled", true)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.monthlyExport").value(true));
        mvc.perform(withJson(auth(put("/api/users/me/monthly-export"), no), Map.of("enabled", false)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.monthlyExport").value(false));
        // Ignore anyone else already in the test database.
        jdbc.update("UPDATE users SET monthly_export = FALSE WHERE monthly_export IS TRUE AND email NOT IN "
                + "(SELECT email FROM users ORDER BY id DESC LIMIT 3)");

        YearMonth month = YearMonth.now(clock);
        assertThat(job().sendFor(month)).isEqualTo(1);
        ArgumentCaptor<MailSender.Attachment> file = ArgumentCaptor.forClass(MailSender.Attachment.class);
        verify(mailSender).send(anyString(), anyString(), anyString(), isNull(), anyString(), file.capture());
        assertThat(new String(file.getValue().content(), 0, 5)).isEqualTo("%PDF-");
        assertThat(file.getValue().fileName()).isEqualTo("liftr-ai-" + month + ".pdf");

        assertThat(job().sendFor(month)).isZero();               // never twice for the same month
        assertThat(job().sendFor(month.plusMonths(1))).isEqualTo(1); // next month again

        // Emails turned off in Settings: no more monthly PDF, even though it's still switched on.
        mvc.perform(withJson(auth(put("/api/users/me/email-updates"), yes), Map.of("enabled", false))).andExpect(status().isOk());
        assertThat(job().sendFor(month.plusMonths(2))).isZero();
    }

    @Test
    void waitsWhenEmailIsNotSetUp() {
        when(mailSender.isConfigured()).thenReturn(false);
        assertThat(job().runIfDue()).isZero();
        verify(mailSender, never()).send(any(), any(), any(), any(), any(), any());
    }
}
