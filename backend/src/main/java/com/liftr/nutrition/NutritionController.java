package com.liftr.nutrition;

import com.liftr.common.security.AuthUser;
import com.liftr.common.web.ClientZone;
import com.liftr.nutrition.dto.*;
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

@Tag(name = "Nutrition")
@RestController
@RequiredArgsConstructor
public class NutritionController {

    private final NutritionService nutritionService;

    @GetMapping("/api/foods")
    public List<FoodResponse> searchFoods(@RequestParam(defaultValue = "") String query) {
        return nutritionService.searchFoods(query);
    }

    @PostMapping("/api/nutrition/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public FoodEntryResponse create(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody FoodEntryRequest request) {
        return nutritionService.create(user.id(), request);
    }

    @PutMapping("/api/nutrition/entries/{id}")
    public FoodEntryResponse update(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                    @Valid @RequestBody FoodEntryRequest request) {
        return nutritionService.update(user.id(), id, request);
    }

    @DeleteMapping("/api/nutrition/entries/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        nutritionService.delete(user.id(), id);
    }

    /** ?date=2026-12-18 (defaults to today in the user's time zone). */
    @GetMapping("/api/nutrition/daily")
    public DailyNutritionResponse daily(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
                                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return nutritionService.daily(user.id(), date != null ? date : LocalDate.now(zone), zone);
    }

    @GetMapping("/api/nutrition/history")
    public List<DailyTotalsResponse> history(@AuthenticationPrincipal AuthUser user, @ClientZone ZoneId zone,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                             @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return nutritionService.history(user.id(), from, to, zone);
    }
}
