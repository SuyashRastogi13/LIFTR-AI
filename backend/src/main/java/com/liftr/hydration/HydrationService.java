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
 * Hydration tracking. The daily goal is the user's own setting (default 2500 ml),
 * not a medical requirement computed from body weight.
 */
@Service
@RequiredArgsConstructor
public class HydrationService {

    public static final int DEFAULT_GOAL_ML = 2500;

    private final WaterEntryRepository repository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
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

    @Transactional(readOnly = true)
    public int goalMl(Long userId) {
        return profileRepository.findByUserId(userId).map(UserProfile::getWaterGoalMl).orElse(DEFAULT_GOAL_ML);
    }

    private List<WaterEntry> between(Long userId, LocalDate from, LocalDate to, ZoneId zone) {
        return repository.findByUserIdAndConsumedAtGreaterThanEqualAndConsumedAtLessThanOrderByConsumedAtAsc(
                userId, DateRanges.startOfDay(from, zone), DateRanges.endOfDay(to, zone));
    }
}
