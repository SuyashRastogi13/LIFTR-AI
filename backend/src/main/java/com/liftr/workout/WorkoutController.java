package com.liftr.workout;

import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import com.liftr.workout.dto.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Tag(name = "Workouts")
@RestController
@RequiredArgsConstructor
public class WorkoutController {

    private final WorkoutService workoutService;

    @GetMapping("/api/exercises")
    public List<ExerciseResponse> exercises(@RequestParam(required = false) MuscleGroup muscleGroup,
                                            @RequestParam(defaultValue = "") String query) {
        return workoutService.exercises(muscleGroup, query);
    }

    @PostMapping("/api/workouts")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkoutResponse create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody WorkoutRequest request) {
        return workoutService.create(user.id(), request);
    }

    @GetMapping("/api/workouts")
    public PageResponse<WorkoutSummary> list(@AuthenticationPrincipal AuthUser user,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size) {
        return workoutService.list(user.id(), page, size);
    }

    @GetMapping("/api/workouts/{id}")
    public WorkoutResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return workoutService.get(user.id(), id);
    }

    @PutMapping("/api/workouts/{id}")
    public WorkoutResponse update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                  @Valid @RequestBody WorkoutRequest request) {
        return workoutService.update(user.id(), id, request);
    }

    @DeleteMapping("/api/workouts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        workoutService.delete(user.id(), id);
    }

    @GetMapping("/api/workouts/exercises/{exerciseId}/history")
    public List<ExerciseHistoryEntry> exerciseHistory(@AuthenticationPrincipal AuthUser user, @PathVariable Long exerciseId) {
        return workoutService.exerciseHistory(user.id(), exerciseId);
    }

    @GetMapping("/api/workouts/personal-records")
    public List<PersonalRecord> personalRecords(@AuthenticationPrincipal AuthUser user) {
        return workoutService.personalRecords(user.id());
    }

    @GetMapping("/api/workouts/stats")
    public WorkoutStats stats(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
                              @RequestParam(defaultValue = "8") int weeks) {
        return workoutService.stats(user.id(), weeks, LocalDate.now(zone));
    }
}
