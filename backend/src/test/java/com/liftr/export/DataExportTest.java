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
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class DataExportTest extends IntegrationTest {

    @MockitoBean MailSender mailSender;
    @Autowired UserRepository userRepository;
    @Autowired DataExportService exportService;
    @Autowired JdbcTemplate jdbc;
    @Autowired Clock clock;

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

    private DataExportJob job(String date) {
        return new DataExportJob(userRepository, exportService, mailSender, jdbc, clock, date, "2027-01-17", "https://example.test");
    }

    @Test
    void jobEmailsEachUserOnceFromTheDate() throws Exception {
        when(mailSender.isConfigured()).thenReturn(true);
        jdbc.update("INSERT INTO data_export_log (user_id) SELECT id FROM users ON CONFLICT DO NOTHING");
        userWithData();
        String tomorrow = LocalDate.now(clock).plusDays(2).toString();

        assertThat(job("").runIfDue()).isZero();          // off when no date is set
        assertThat(job(tomorrow).runIfDue()).isZero();    // not yet
        assertThat(job("2000-01-01").runIfDue()).isEqualTo(1);
        ArgumentCaptor<MailSender.Attachment> file = ArgumentCaptor.forClass(MailSender.Attachment.class);
        verify(mailSender).send(anyString(), anyString(), anyString(), isNull(), anyString(), file.capture());
        assertThat(new String(file.getValue().content(), 0, 5)).isEqualTo("%PDF-");

        assertThat(job("2000-01-01").runIfDue()).isZero(); // never twice
    }

    @Test
    void jobWaitsWhenEmailIsNotSetUp() throws Exception {
        when(mailSender.isConfigured()).thenReturn(false);
        userWithData();
        assertThat(job("2000-01-01").runIfDue()).isZero();
        verify(mailSender, never()).send(any(), any(), any(), any(), any(), any());
    }
}
