package com.liftr.plan;

import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import com.liftr.plan.dto.PlanRequest;
import com.liftr.plan.dto.PlanResponse;
import com.liftr.plan.dto.PlanSummary;
import com.liftr.workout.dto.WorkoutResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Tag(name = "Workout plans")
@RestController
@RequestMapping("/api/workout-plans")
@RequiredArgsConstructor
public class PlanController {

    private final PlanService planService;

    @GetMapping("/templates")
    public List<PlanResponse> templates() {
        return planService.templates();
    }

    @GetMapping
    public List<PlanSummary> list(@AuthenticationPrincipal AuthUser user) {
        return planService.list(user.id());
    }

    @GetMapping("/{id}")
    public PlanResponse get(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return planService.get(user.id(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanResponse create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody PlanRequest request) {
        return planService.create(user.id(), request);
    }

    @PutMapping("/{id}")
    public PlanResponse update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                               @Valid @RequestBody PlanRequest request) {
        return planService.update(user.id(), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        planService.delete(user.id(), id);
    }

    /** ?day=MONDAY&date=2026-12-21 (date defaults to today). */
    @PostMapping("/{id}/complete")
    @ResponseStatus(HttpStatus.CREATED)
    public WorkoutResponse complete(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone, @PathVariable Long id,
                                    @RequestParam DayOfWeek day,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return planService.completeDay(user.id(), id, day, date != null ? date : LocalDate.now(zone));
    }
}
