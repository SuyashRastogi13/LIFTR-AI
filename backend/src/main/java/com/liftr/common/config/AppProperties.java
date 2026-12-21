package com.liftr.common.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Typed access to the "app:" section of application.yml.
 * A Java record is an immutable data class: Spring fills it once at startup.
 * @Validated makes startup fail if, for example, the JWT secret is too short.
 */
@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cors cors, List<String> adminEmails) {

    /** Emails that become ADMIN when they register or log in (from ADMIN_EMAILS). */
    public List<String> adminEmails() {
        return adminEmails == null ? List.of() : adminEmails;
    }


    public record Jwt(
            @NotBlank @Size(min = 32, message = "JWT secret must be at least 32 characters") String secret,
            long expirationMinutes,
            long rememberMinutes) {
    }

    public record Cors(List<String> allowedOrigins) {
    }
}
