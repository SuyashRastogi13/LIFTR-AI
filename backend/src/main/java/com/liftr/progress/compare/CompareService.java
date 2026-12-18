package com.liftr.progress.compare;

import com.liftr.common.exception.BadRequestException;
import com.liftr.common.web.DateRanges;
import com.liftr.hydration.HydrationService;
import com.liftr.hydration.dto.HydrationDay;
import com.liftr.nutrition.NutritionService;
import com.liftr.nutrition.dto.DailyTotalsResponse;
import com.liftr.progress.ProgressEntry;
import com.liftr.progress.ProgressEntryRepository;
import com.liftr.progress.compare.CompareDtos.CompareResponse;
import com.liftr.progress.compare.CompareDtos.PeriodStats;
import com.liftr.workout.WorkoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Compares two date ranges side by side, e.g. this month against last month. */
@Service
@RequiredArgsConstructor
public class CompareService {

    private final NutritionService nutritionService;
    private final HydrationService hydrationService;
    private final WorkoutRepository workoutRepository;
    private final ProgressEntryRepository progressRepository;

    @Transactional(readOnly = true)
    public CompareResponse compare(Long userId, LocalDate aFrom, LocalDate aTo, LocalDate bFrom, LocalDate bTo,
                                   ZoneId zone) {
        return new CompareResponse(period(userId, aFrom, aTo, zone), period(userId, bFrom, bTo, zone));
    }

    PeriodStats period(Long userId, LocalDate from, LocalDate to, ZoneId zone) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new BadRequestException("Each period needs a start date on or before its end date.");
        }
        DateRanges.validate(from, to);
        int days = (int) ChronoUnit.DAYS.between(from, to) + 1;

        List<DailyTotalsResponse> food = nutritionService.history(userId, from, to, zone).stream()
                .filter(d -> d.entryCount() > 0).toList();
        Integer avgKcal = food.isEmpty() ? null
                : (int) Math.round(food.stream().mapToDouble(d -> d.totals().calories().doubleValue()).average().orElse(0));
        Integer avgProtein = food.isEmpty() ? null
                : (int) Math.round(food.stream().mapToDouble(d -> d.totals().proteinG().doubleValue()).average().orElse(0));

        List<HydrationDay> water = hydrationService.history(userId, from, to, zone).stream()
                .filter(d -> d.totalMl() > 0).toList();
        Integer avgWater = water.isEmpty() ? null
                : (int) Math.round(water.stream().mapToInt(HydrationDay::totalMl).average().orElse(0));

        long workouts = workoutRepository.countByUserIdAndWorkoutDateBetween(userId, from, to);
        double perWeek = Math.round(workouts * 7.0 / days * 10) / 10.0;

        List<ProgressEntry> weights = progressRepository.findByUserIdAndEntryDateBetweenOrderByEntryDateAsc(userId, from, to);
        Double start = weights.isEmpty() ? null : weights.get(0).getWeightKg().doubleValue();
        Double end = weights.isEmpty() ? null : weights.get(weights.size() - 1).getWeightKg().doubleValue();
        Double avg = weights.isEmpty() ? null
                : Math.round(weights.stream().mapToDouble(w -> w.getWeightKg().doubleValue()).average().orElse(0) * 10) / 10.0;

        return new PeriodStats(from, to, days, food.size(), avgKcal, avgProtein, water.size(), avgWater,
                workouts, perWeek, weights.size(), start, end, avg);
    }
}
