package com.liftr.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Limits for the AI features, from "app.ai" in application.yml.
 *
 * @param requestsPerHour  AI calls each user may make per hour
 * @param maxMessageChars  longest chat message accepted
 * @param maxHistoryTurns  earlier chat turns the browser may send back
 */
@Validated
@ConfigurationProperties(prefix = "app.ai")
public record AiProperties(
        @Min(1) @Max(1000) int requestsPerHour,
        @Min(50) @Max(4000) int maxMessageChars,
        @Min(0) @Max(20) int maxHistoryTurns) {
}
