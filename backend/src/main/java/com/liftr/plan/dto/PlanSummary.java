package com.liftr.plan.dto;

import com.liftr.plan.PlanSource;

public record PlanSummary(Long id, String name, PlanSource source, boolean active, int trainingDays, int exerciseCount) {
}
