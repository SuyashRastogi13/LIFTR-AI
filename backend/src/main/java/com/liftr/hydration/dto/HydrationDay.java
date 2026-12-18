package com.liftr.hydration.dto;

import java.time.LocalDate;

public record HydrationDay(LocalDate date, int totalMl, int goalMl) {
}
