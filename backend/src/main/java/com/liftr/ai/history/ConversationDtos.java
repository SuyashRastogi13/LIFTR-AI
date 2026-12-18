package com.liftr.ai.history;

import java.time.Instant;
import java.util.List;

/** Shapes returned by the saved-chat endpoints. */
public final class ConversationDtos {

    private ConversationDtos() {
    }

    public record ConversationSummary(Long id, String title, Instant updatedAt) {
    }

    public record MessageResponse(Long id, String role, String content, boolean fallback, Instant createdAt) {
    }

    public record ConversationResponse(Long id, String title, Instant updatedAt, List<MessageResponse> messages) {
    }
}
