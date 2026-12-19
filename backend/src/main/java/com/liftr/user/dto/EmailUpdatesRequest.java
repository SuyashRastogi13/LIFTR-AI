package com.liftr.user.dto;

import jakarta.validation.constraints.NotNull;

/** Turn non-essential emails (the monthly PDF and future updates) on or off. */
public record EmailUpdatesRequest(@NotNull Boolean enabled) {
}
