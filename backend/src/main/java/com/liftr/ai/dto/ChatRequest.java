package com.liftr.ai.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * A chat message. Chats aren't saved on the server (agreed v1 scope), so the
 * browser sends the last few turns back for context. Sizes are capped here;
 * the exact limits from app.ai are checked again in the service.
 */
public record ChatRequest(
        @NotBlank @Size(max = 4000) String message,
        @Size(max = 20) List<@Valid Turn> history) {

    public enum Role { USER, ASSISTANT }

    public record Turn(@NotNull Role role, @NotBlank @Size(max = 4000) String content) {
    }
}
