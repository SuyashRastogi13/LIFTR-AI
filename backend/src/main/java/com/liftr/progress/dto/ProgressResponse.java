package com.liftr.progress.dto;

import com.liftr.progress.ProgressEntry;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProgressResponse(Long id, LocalDate entryDate, BigDecimal weightKg, BigDecimal waistCm,
                               BigDecimal chestCm, BigDecimal armCm, BigDecimal hipCm, BigDecimal bodyFatPct) {

    public static ProgressResponse from(ProgressEntry e) {
        return new ProgressResponse(e.getId(), e.getEntryDate(), e.getWeightKg(), e.getWaistCm(), e.getChestCm(),
                e.getArmCm(), e.getHipCm(), e.getBodyFatPct());
    }
}
