package com.liftr.hydration.dto;

import com.liftr.hydration.WaterEntry;

import java.time.Instant;

public record WaterEntryResponse(Long id, int amountMl, Instant consumedAt) {

    public static WaterEntryResponse from(WaterEntry e) {
        return new WaterEntryResponse(e.getId(), e.getAmountMl(), e.getConsumedAt());
    }
}
