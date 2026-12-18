package com.liftr.nutrition;

import com.liftr.common.exception.NotFoundException;
import com.liftr.common.web.DateRanges;
import com.liftr.nutrition.dto.*;
import com.liftr.user.UserProfile;
import com.liftr.user.UserProfileRepository;
import com.liftr.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class NutritionService {

    private static final int SEARCH_LIMIT = 20;

    private final FoodRepository foodRepository;
    private final FoodEntryRepository entryRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<FoodResponse> searchFoods(String query) {
        String q = query == null ? "" : query.trim();
        return foodRepository.search(q, PageRequest.of(0, SEARCH_LIMIT))
                .stream().map(FoodResponse::from).toList();
    }

    @Transactional
    public FoodEntryResponse create(Long userId, FoodEntryRequest req) {
        FoodEntry entry = new FoodEntry();
        entry.setUser(userRepository.getReferenceById(userId));
        apply(entry, req);
        return FoodEntryResponse.from(entryRepository.save(entry));
    }

    @Transactional
    public FoodEntryResponse update(Long userId, Long entryId, FoodEntryRequest req) {
        FoodEntry entry = findOwned(userId, entryId);
        apply(entry, req);
        return FoodEntryResponse.from(entry);
    }

    @Transactional
    public void delete(Long userId, Long entryId) {
        entryRepository.delete(findOwned(userId, entryId));
    }

    @Transactional(readOnly = true)
    public DailyNutritionResponse daily(Long userId, LocalDate date, ZoneId zone) {
        List<FoodEntry> entries = entriesBetween(userId, date, date, zone);
        NutritionTotals totals = sum(entries);
        NutritionTotals targets = profileRepository.findByUserId(userId).map(NutritionService::targetsOf).orElse(null);
        NutritionTotals remaining = targets == null ? null : new NutritionTotals(
                targets.calories().subtract(totals.calories()), targets.proteinG().subtract(totals.proteinG()),
                targets.carbsG().subtract(totals.carbsG()), targets.fatG().subtract(totals.fatG()));
        return new DailyNutritionResponse(date, entries.stream().map(FoodEntryResponse::from).toList(),
                totals, targets, remaining);
    }

    /** One row per day in [from, to], including days with nothing logged (zeros), so charts have no gaps. */
    @Transactional(readOnly = true)
    public List<DailyTotalsResponse> history(Long userId, LocalDate from, LocalDate to, ZoneId zone) {
        DateRanges.validate(from, to);
        Map<LocalDate, List<FoodEntry>> byDay = entriesBetween(userId, from, to, zone).stream()
                .collect(Collectors.groupingBy(e -> LocalDate.ofInstant(e.getConsumedAt(), zone), TreeMap::new,
                        Collectors.toList()));
        return from.datesUntil(to.plusDays(1))
                .map(d -> {
                    List<FoodEntry> list = byDay.getOrDefault(d, List.of());
                    return new DailyTotalsResponse(d, sum(list), list.size());
                })
                .toList();
    }

    /** Totals for one day; used by the dashboard. */
    @Transactional(readOnly = true)
    public NutritionTotals totalsFor(Long userId, LocalDate date, ZoneId zone) {
        return sum(entriesBetween(userId, date, date, zone));
    }

    // ---- helpers ----

    private List<FoodEntry> entriesBetween(Long userId, LocalDate from, LocalDate to, ZoneId zone) {
        return entryRepository.findByUserIdAndConsumedAtGreaterThanEqualAndConsumedAtLessThanOrderByConsumedAtAsc(
                userId, DateRanges.startOfDay(from, zone), DateRanges.endOfDay(to, zone));
    }

    private FoodEntry findOwned(Long userId, Long entryId) {
        return entryRepository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new NotFoundException("Food entry not found"));
    }

    /** Copies the request into the entity, multiplying per-serving values by servings. */
    private void apply(FoodEntry entry, FoodEntryRequest req) {
        BigDecimal servings = req.servings();
        if (req.foodId() != null) {
            Food food = foodRepository.findById(req.foodId())
                    .orElseThrow(() -> new NotFoundException("Food not found"));
            entry.setFood(food);
            entry.setFoodName(food.getName());
            setValues(entry, servings, food.getCalories(), food.getProteinG(), food.getCarbsG(), food.getFatG());
        } else {
            entry.setFood(null);
            entry.setFoodName(req.foodName().trim());
            setValues(entry, servings, req.calories(), req.proteinG(), req.carbsG(), req.fatG());
        }
        entry.setMealType(req.mealType());
        entry.setServings(servings.setScale(2, RoundingMode.HALF_UP));
        entry.setConsumedAt(req.consumedAt() != null ? req.consumedAt() : clock.instant());
    }

    private static void setValues(FoodEntry e, BigDecimal servings, BigDecimal kcal, BigDecimal p, BigDecimal c, BigDecimal f) {
        Function<BigDecimal, BigDecimal> times = v -> v.multiply(servings).setScale(1, RoundingMode.HALF_UP);
        e.setCalories(times.apply(kcal));
        e.setProteinG(times.apply(p));
        e.setCarbsG(times.apply(c));
        e.setFatG(times.apply(f));
    }

    private static NutritionTotals sum(List<FoodEntry> entries) {
        NutritionTotals t = NutritionTotals.ZERO;
        for (FoodEntry e : entries) {
            t = t.plus(e.getCalories(), e.getProteinG(), e.getCarbsG(), e.getFatG());
        }
        return t;
    }

    private static NutritionTotals targetsOf(UserProfile p) {
        if (p.getCalorieTarget() == null) {
            return null;
        }
        return new NutritionTotals(BigDecimal.valueOf(p.getCalorieTarget()), BigDecimal.valueOf(p.getProteinTargetG()),
                BigDecimal.valueOf(p.getCarbsTargetG()), BigDecimal.valueOf(p.getFatTargetG()));
    }
}
