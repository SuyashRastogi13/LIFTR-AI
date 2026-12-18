package com.liftr.hydration.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;

import java.time.Instant;

/** Quick-add buttons send 150, 250 or 500; "custom" sends any amount up to 2 litres at once. */
public record WaterEntryRequest(@NotNull @Min(10) @Max(2000) Integer amountMl, @PastOrPresent Instant consumedAt) {
}
