package com.liftr.ai.dto;

import java.time.Instant;

/**
 * @param reply    the coach's answer (plain text with simple "- " bullets)
 * @param fallback       true when the AI was unavailable and the reply was built from the user's logs instead
 * @param conversationId the saved chat this message belongs to
 */
public record ChatResponse(String reply, boolean fallback, Instant generatedAt, Long conversationId) {
}
