package com.liftr.hydration;

import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import com.liftr.hydration.dto.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Tag(name = "Hydration")
@RestController
@RequestMapping("/api/hydration")
@RequiredArgsConstructor
public class HydrationController {

    private final HydrationService hydrationService;

    @PostMapping("/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public WaterEntryResponse add(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody WaterEntryRequest request) {
        return hydrationService.add(user.id(), request);
    }

    @DeleteMapping("/entries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        hydrationService.delete(user.id(), id);
    }

    @PutMapping("/goal")
    public java.util.Map<String, Integer> setGoal(@AuthenticationPrincipal AuthUser user,
                                                  @Valid @RequestBody WaterGoalRequest request) {
        return java.util.Map.of("goalMl", hydrationService.setGoal(user.id(), request));
    }

    @GetMapping("/daily")
    public DailyHydrationResponse daily(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return hydrationService.daily(user.id(), date != null ? date : LocalDate.now(zone), zone);
    }

    @GetMapping("/history")
    public List<HydrationDay> history(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return hydrationService.history(user.id(), from, to, zone);
    }
}
