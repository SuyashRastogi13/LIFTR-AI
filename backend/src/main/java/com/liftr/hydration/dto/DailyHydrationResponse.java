package com.liftr.hydration.dto;

import java.time.LocalDate;
import java.util.List;

/** percent is capped at 100 for progress bars; totalMl shows the real amount. */
public record DailyHydrationResponse(LocalDate date, int totalMl, int goalMl, int remainingMl, int percent,
                                     List<WaterEntryResponse> entries) {
}
