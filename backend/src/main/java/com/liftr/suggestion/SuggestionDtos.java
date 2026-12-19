package com.liftr.suggestion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class SuggestionDtos {

    private SuggestionDtos() {
    }

    public enum Category { IDEA, PROBLEM, OTHER }

    public record SuggestionRequest(@NotNull Category category, @NotBlank @Size(min = 5, max = 2000) String message) {
    }

    /** What the sender sees: their own suggestions. */
    public record MySuggestion(Long id, Category category, String message, Instant createdAt) {
    }

    /** What admins see: every suggestion, with who sent it. */
    public record AdminSuggestion(Long id, Category category, String message, Instant createdAt,
                                  Long userId, String userName, String userEmail) {
    }
}
