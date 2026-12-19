package com.liftr.common.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Settings the website needs before anyone logs in. Only values that are meant
 * to be public: a Sentry DSN only lets a browser send error reports, it can't
 * read anything back.
 */
@RestController
public class PublicConfigController {

    public record PublicConfig(String sentryDsn, String environment) {}

    private final PublicConfig config;

    public PublicConfigController(@Value("${app.sentry.frontend-dsn:}") String frontendDsn,
                                  @Value("${sentry.dsn:}") String backendDsn,
                                  @Value("${sentry.environment:local}") String environment) {
        // The website can have its own Sentry project; if not, it shares the backend's.
        String dsn = frontendDsn != null && !frontendDsn.isBlank() ? frontendDsn : backendDsn;
        this.config = new PublicConfig(dsn == null || dsn.isBlank() ? null : dsn.trim(), environment);
    }

    @GetMapping("/api/public/config")
    public PublicConfig config() {
        return config;
    }
}
