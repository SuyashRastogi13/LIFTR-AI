package com.liftr.progress.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Entries for the chart plus a summary of the window.
 * The change values describe the scale and tape only: they can't tell fat from muscle.
 */
public record ProgressHistoryResponse(List<ProgressResponse> entries, Summary summary) {

    public record Summary(LocalDate firstDate, LocalDate latestDate, BigDecimal startWeightKg,
                          BigDecimal latestWeightKg, BigDecimal weightChangeKg, BigDecimal waistChangeCm,
                          int entryCount, String note) {
    }
}
