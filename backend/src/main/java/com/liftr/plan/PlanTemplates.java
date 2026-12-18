package com.liftr.plan;

import com.liftr.plan.dto.PlanResponse;
import com.liftr.workout.Exercise;
import com.liftr.workout.ExerciseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.time.DayOfWeek.*;

/**
 * The three built-in templates. They're defined in code (by exercise name) and
 * turned into the normal plan shape, so the user can save one as-is or edit it first.
 */
@Component
@RequiredArgsConstructor
public class PlanTemplates {

    private record Slot(String exercise, int sets, String reps, int restSeconds) {
    }

    private record Template(String name, String description, Map<DayOfWeek, List<Slot>> days) {
    }

    private static final List<Slot> FULL_BODY_A = List.of(
            new Slot("Goblet squat", 3, "8-12", 90), new Slot("Dumbbell bench press", 3, "8-12", 90),
            new Slot("Lat pulldown", 3, "8-12", 90), new Slot("Dumbbell shoulder press", 2, "10-12", 60),
            new Slot("Plank", 3, "30", 45));
    private static final List<Slot> FULL_BODY_B = List.of(
            new Slot("Romanian deadlift", 3, "8-12", 90), new Slot("Push-up", 3, "8-15", 60),
            new Slot("Seated cable row", 3, "10-12", 90), new Slot("Walking lunge", 2, "10", 60),
            new Slot("Dead bug", 2, "10", 45));
    private static final List<Slot> UPPER = List.of(
            new Slot("Barbell bench press", 4, "6-10", 120), new Slot("Barbell row", 4, "6-10", 120),
            new Slot("Overhead press", 3, "8-10", 90), new Slot("Lat pulldown", 3, "10-12", 90),
            new Slot("Dumbbell curl", 2, "10-12", 60), new Slot("Triceps pushdown", 2, "10-12", 60));
    private static final List<Slot> LOWER = List.of(
            new Slot("Barbell back squat", 4, "6-10", 150), new Slot("Romanian deadlift", 3, "8-10", 120),
            new Slot("Leg press", 3, "10-12", 90), new Slot("Leg curl", 3, "10-12", 60),
            new Slot("Standing calf raise", 3, "12-15", 60), new Slot("Hanging leg raise", 3, "10", 60));
    private static final List<Slot> PUSH = List.of(
            new Slot("Barbell bench press", 4, "6-10", 120), new Slot("Incline dumbbell press", 3, "8-12", 90),
            new Slot("Dumbbell shoulder press", 3, "8-12", 90), new Slot("Lateral raise", 3, "12-15", 60),
            new Slot("Triceps pushdown", 3, "10-12", 60));
    private static final List<Slot> PULL = List.of(
            new Slot("Pull-up", 3, "6-10", 120), new Slot("Barbell row", 3, "8-10", 120),
            new Slot("Seated cable row", 3, "10-12", 90), new Slot("Face pull", 3, "12-15", 60),
            new Slot("Hammer curl", 3, "10-12", 60));
    private static final List<Slot> LEGS = List.of(
            new Slot("Barbell back squat", 4, "6-10", 150), new Slot("Romanian deadlift", 3, "8-10", 120),
            new Slot("Walking lunge", 3, "10", 90), new Slot("Leg extension", 3, "12-15", 60),
            new Slot("Standing calf raise", 3, "12-15", 60), new Slot("Plank", 3, "30-45", 45));

    private static final List<Template> TEMPLATES = List.of(
            new Template("Beginner full body",
                    "Three full-body sessions a week, alternating A and B. Good first plan for learning the main lifts.",
                    Map.of(MONDAY, FULL_BODY_A, WEDNESDAY, FULL_BODY_B, FRIDAY, FULL_BODY_A)),
            new Template("Upper / lower split",
                    "Four days: each muscle group trained twice a week. Suits people with a few months of training.",
                    Map.of(MONDAY, UPPER, TUESDAY, LOWER, THURSDAY, UPPER, FRIDAY, LOWER)),
            new Template("Push / pull / legs",
                    "Three focused days. Run it once a week (3 days) or twice through (6 days) when recovery allows.",
                    Map.of(MONDAY, PUSH, WEDNESDAY, PULL, FRIDAY, LEGS)));

    private final ExerciseRepository exerciseRepository;

    public List<PlanResponse> all() {
        Map<String, Exercise> byName = exerciseRepository.findAll().stream()
                .collect(Collectors.toMap(Exercise::getName, Function.identity()));
        return TEMPLATES.stream().map(t -> toResponse(t, byName)).toList();
    }

    private static PlanResponse toResponse(Template t, Map<String, Exercise> byName) {
        List<PlanResponse.Day> days = new ArrayList<>();
        t.days().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry -> days.add(new PlanResponse.Day(entry.getKey(), entry.getValue().stream().map(slot -> {
                    Exercise e = byName.get(slot.exercise());
                    if (e == null) {
                        throw new IllegalStateException("Template exercise missing from library: " + slot.exercise());
                    }
                    return new PlanResponse.Item(e.getId(), e.getName(), e.getMuscleGroup(), slot.sets(), slot.reps(),
                            null, slot.restSeconds());
                }).toList())));
        return new PlanResponse(null, t.name(), t.description(), PlanSource.TEMPLATE, false, days);
    }
}
