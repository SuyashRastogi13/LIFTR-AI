package com.liftr.hydration;

import com.liftr.common.exception.NotFoundException;
import com.liftr.common.web.DateRanges;
import com.liftr.hydration.dto.*;
import com.liftr.user.UserProfile;
import com.liftr.user.UserProfileRepository;
import com.liftr.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Hydration tracking. The daily goal is the user's own setting (default 2500 ml).
 * The app can SUGGEST a goal from body weight (and creatine use), but the user
 * decides whether to use it: it's a rule of thumb, not a medical requirement.
 */
@Service
@RequiredArgsConstructor
public class HydrationService {

    public static final int DEFAULT_GOAL_ML = 2500;
    /** Common rule of thumb: about 35 ml of water per kg of body weight per day. */
    static final int ML_PER_KG = 35;
    /** Creatine pulls water into muscle; people taking it are usually told to drink roughly 0.5-1 L more. */
    static final int CREATINE_EXTRA_ML = 750;

    private final WaterEntryRepository repository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final com.liftr.progress.ProgressEntryRepository progressRepository;
    private final Clock clock;

    @Transactional
    public WaterEntryResponse add(Long userId, WaterEntryRequest req) {
        WaterEntry e = new WaterEntry();
        e.setUser(userRepository.getReferenceById(userId));
        e.setAmountMl(req.amountMl());
        e.setConsumedAt(req.consumedAt() != null ? req.consumedAt() : clock.instant());
        return WaterEntryResponse.from(repository.save(e));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        repository.delete(repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Water entry not found")));
    }

    @Transactional(readOnly = true)
    public DailyHydrationResponse daily(Long userId, LocalDate date, ZoneId zone) {
        List<WaterEntry> entries = between(userId, date, date, zone);
        int total = entries.stream().mapToInt(WaterEntry::getAmountMl).sum();
        int goal = goalMl(userId);
        int percent = (int) Math.min(100, Math.round(total * 100.0 / goal));
        return new DailyHydrationResponse(date, total, goal, Math.max(0, goal - total), percent,
                entries.stream().map(WaterEntryResponse::from).toList());
    }

    @Transactional(readOnly = true)
    public List<HydrationDay> history(Long userId, LocalDate from, LocalDate to, ZoneId zone) {
        DateRanges.validate(from, to);
        int goal = goalMl(userId);
        Map<LocalDate, Integer> byDay = between(userId, from, to, zone).stream()
                .collect(Collectors.groupingBy(e -> LocalDate.ofInstant(e.getConsumedAt(), zone),
                        Collectors.summingInt(WaterEntry::getAmountMl)));
        return from.datesUntil(to.plusDays(1)).map(d -> new HydrationDay(d, byDay.getOrDefault(d, 0), goal)).toList();
    }

    /** Changes the daily goal. Needs a profile, because that's where the goal is stored. */
    @Transactional
    public int setGoal(Long userId, WaterGoalRequest req) {
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Complete your fitness profile first"));
        profile.setWaterGoalMl(req.goalMl());
        return profile.getWaterGoalMl();
    }

    /** Works out a goal from the latest weight and the creatine setting. Nothing is saved. */
    @Transactional(readOnly = true)
    public GoalSuggestionResponse suggestGoal(Long userId) {
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Complete your fitness profile first"));
        double weight = progressRepository.findFirstByUserIdOrderByEntryDateDesc(userId)
                .map(e -> e.getWeightKg().doubleValue())
                .orElse(profile.getWeightKg().doubleValue());
        return suggestion(weight, profile.isTakesCreatine(), profile.getWaterGoalMl());
    }

    /** Saves whether the user takes creatine and returns the updated suggestion. The goal itself is unchanged. */
    @Transactional
    public GoalSuggestionResponse setCreatine(Long userId, CreatineRequest req) {
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Complete your fitness profile first"));
        profile.setTakesCreatine(req.takesCreatine());
        return suggestGoal(userId);
    }

    static GoalSuggestionResponse suggestion(double weightKg, boolean creatine, int currentGoalMl) {
        int base = (int) Math.round(weightKg * ML_PER_KG);
        int extra = creatine ? CREATINE_EXTRA_ML : 0;
        int suggested = (int) (Math.round((base + extra) / 50.0) * 50);
        suggested = Math.max(1500, Math.min(6000, suggested));
        String note = creatine
                ? "About 35 ml per kg of body weight, plus about 750 ml because you take creatine. "
                  + "Drink more on hot days and training days. A rule of thumb, not medical advice."
                : "About 35 ml per kg of body weight. Drink more on hot days and training days. "
                  + "A rule of thumb, not medical advice.";
        return new GoalSuggestionResponse(creatine, Math.round(weightKg * 10) / 10.0, base, extra, suggested,
                currentGoalMl, note);
    }

    @Transactional(readOnly = true)
    public int goalMl(Long userId) {
        return profileRepository.findByUserId(userId).map(UserProfile::getWaterGoalMl).orElse(DEFAULT_GOAL_ML);
    }

    private List<WaterEntry> between(Long userId, LocalDate from, LocalDate to, ZoneId zone) {
        return repository.findByUserIdAndConsumedAtGreaterThanEqualAndConsumedAtLessThanOrderByConsumedAtAsc(
                userId, DateRanges.startOfDay(from, zone), DateRanges.endOfDay(to, zone));
    }
}
