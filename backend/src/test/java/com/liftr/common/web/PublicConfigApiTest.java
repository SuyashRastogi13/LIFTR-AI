package com.liftr.common.web;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PublicConfigApiTest extends IntegrationTest {

    @Test
    void publicConfigNeedsNoLoginAndHasNoDsnWhenSentryIsOff() throws Exception {
        mvc.perform(get("/api/public/config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sentryDsn").doesNotExist());
    }
}
