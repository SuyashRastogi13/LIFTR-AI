package com.liftr.user.dto;

import jakarta.validation.constraints.NotNull;

/** The user's answer to "Email me a PDF of my data every month?" */
public record MonthlyExportRequest(@NotNull Boolean enabled) {
}
