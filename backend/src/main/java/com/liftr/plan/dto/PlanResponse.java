package com.liftr.plan.dto;

import com.liftr.plan.PlanExercise;
import com.liftr.plan.PlanSource;
import com.liftr.plan.WorkoutPlan;
import com.liftr.workout.MuscleGroup;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

public record PlanResponse(Long id, String name, String description, PlanSource source, boolean active, List<Day> days) {

    public record Day(DayOfWeek dayOfWeek, List<Item> exercises) {
    }

    public record Item(Long exerciseId, String exerciseName, MuscleGroup muscleGroup, int sets, String reps,
                       BigDecimal targetWeightKg, Integer restSeconds) {

        public static Item from(PlanExercise pe) {
            return new Item(pe.getExercise().getId(), pe.getExercise().getName(), pe.getExercise().getMuscleGroup(),
                    pe.getSets(), pe.getReps(), pe.getTargetWeightKg(), pe.getRestSeconds());
        }
    }

    public static PlanResponse from(WorkoutPlan p) {
        Map<DayOfWeek, List<Item>> byDay = p.getExercises().stream()
                .sorted((a, b) -> a.getDayOfWeek() == b.getDayOfWeek()
                        ? Integer.compare(a.getPosition(), b.getPosition())
                        : a.getDayOfWeek().compareTo(b.getDayOfWeek()))
                .collect(Collectors.groupingBy(PlanExercise::getDayOfWeek, TreeMap::new,
                        Collectors.mapping(Item::from, Collectors.toList())));
        List<Day> days = byDay.entrySet().stream().map(e -> new Day(e.getKey(), e.getValue())).toList();
        return new PlanResponse(p.getId(), p.getName(), p.getDescription(), p.getSource(), p.isActive(), days);
    }
}
