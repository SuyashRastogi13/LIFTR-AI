package com.liftr.ai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * A chat message. Pass conversationId to continue a saved chat (its earlier
 * messages are loaded on the server); leave it empty to start a new one.
 * history is only used when there is no conversationId. Sizes are capped here;
 * the exact limits from app.ai are checked again in the service.
 */
public record ChatRequest(
        @NotBlank @Size(max = 4000) String message,
        @Size(max = 20) List<@Valid Turn> history,
        Long conversationId) {

    public ChatRequest(String message, List<Turn> history) {
        this(message, history, null);
    }

    public enum Role { USER, ASSISTANT }

    public record Turn(@NotNull Role role, @NotBlank @Size(max = 4000) String content) {
    }
}
