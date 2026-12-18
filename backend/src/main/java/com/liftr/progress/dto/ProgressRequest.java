package com.liftr.progress.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProgressRequest(
        @NotNull LocalDate entryDate,
        @NotNull @DecimalMin("30.0") @DecimalMax("300.0") BigDecimal weightKg,
        @DecimalMin("30.0") @DecimalMax("250.0") BigDecimal waistCm,
        @DecimalMin("40.0") @DecimalMax("250.0") BigDecimal chestCm,
        @DecimalMin("10.0") @DecimalMax("100.0") BigDecimal armCm,
        @DecimalMin("40.0") @DecimalMax("250.0") BigDecimal hipCm,
        @DecimalMin("2.0") @DecimalMax("70.0") BigDecimal bodyFatPct) {
}
