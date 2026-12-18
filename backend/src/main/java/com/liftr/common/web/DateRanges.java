package com.liftr.common.web;

import com.liftr.common.exception.BadRequestException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Helpers for turning calendar dates in the user's time zone into UTC instants for queries. */
public final class DateRanges {

    public static final int MAX_HISTORY_DAYS = 366;

    private DateRanges() {
    }

    public static Instant startOfDay(LocalDate date, ZoneId zone) {
        return date.atStartOfDay(zone).toInstant();
    }

    /** Exclusive end: the start of the next day. */
    public static Instant endOfDay(LocalDate date, ZoneId zone) {
        return date.plusDays(1).atStartOfDay(zone).toInstant();
    }

    public static void validate(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BadRequestException("'from' must be on or before 'to'");
        }
        if (from.plusDays(MAX_HISTORY_DAYS).isBefore(to)) {
            throw new BadRequestException("Date range can be at most " + MAX_HISTORY_DAYS + " days");
        }
    }
}
