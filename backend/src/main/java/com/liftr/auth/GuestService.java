package com.liftr.auth;

import com.liftr.auth.dto.AuthResponse;
import com.liftr.auth.dto.RegisterRequest;
import com.liftr.common.exception.BadRequestException;
import com.liftr.common.exception.ConflictException;
import com.liftr.hydration.HydrationService;
import com.liftr.hydration.dto.WaterEntryRequest;
import com.liftr.nutrition.MealType;
import com.liftr.nutrition.NutritionService;
import com.liftr.nutrition.dto.FoodEntryRequest;
import com.liftr.plan.PlanService;
import com.liftr.plan.PlanSource;
import com.liftr.plan.dto.PlanRequest;
import com.liftr.progress.ProgressService;
import com.liftr.progress.dto.ProgressRequest;
import com.liftr.user.*;
import com.liftr.user.dto.ProfileRequest;
import com.liftr.workout.WorkoutService;
import com.liftr.workout.dto.WorkoutRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;

/**
 * Guest mode: a fresh, private account filled with two weeks of sample data,
 * so people can try every page without signing up. Each guest gets their own
 * account (guests never see each other's data), it is deleted after a day,
 * and it can be saved as a real account at any time without losing anything.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GuestService {

    static final Duration LIFETIME = Duration.ofHours(24);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final ProfileService profileService;
    private final NutritionService nutritionService;
    private final WorkoutService workoutService;
    private final HydrationService hydrationService;
    private final ProgressService progressService;
    private final PlanService planService;
    private final WelcomeEmailService welcomeEmail;
    private final Clock clock;

    @Transactional
    public AuthResponse start(ZoneId zone) {
        byte[] secret = new byte[24];
        RANDOM.nextBytes(secret);
        String id = HexFormat.of().formatHex(secret, 0, 8);
        // ".invalid" is a reserved domain: nothing can ever be emailed to it.
        User user = new User("guest-" + id + "@guest.liftr.invalid", passwordEncoder.encode(HexFormat.of().formatHex(secret)), "Guest");
        user.setGuestExpiresAt(clock.instant().plus(LIFETIME));
        user.setEmailUpdates(false);
        user.setMonthlyExport(false);
        userRepository.save(user);
        seed(user.getId(), zone);
        return authService.freshToken(user.getId(), false);
    }

    /** Turns a guest into a normal account, keeping everything they logged. */
    @Transactional
    public AuthResponse claim(Long userId, RegisterRequest request) {
        User user = userRepository.findById(userId).orElseThrow();
        if (!user.isGuest()) throw new BadRequestException("This account is already saved.");
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setGuestExpiresAt(null);
        user.setEmailUpdates(true);
        user.setMonthlyExport(null); // ask about the monthly PDF like any new account
        userRepository.flush();
        authService.promoteIfListedAdmin(user);
        welcomeEmail.sendAfterSignUp(user.getId(), user.getEmail(), user.getFullName());
        return authService.freshToken(user.getId(), false);
    }

    /** "Leave guest mode": deletes the guest and their sample data now. */
    @Transactional
    public void leave(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        if (!user.isGuest()) throw new BadRequestException("Only guest accounts can be removed this way.");
        userRepository.deleteWithEverything(userId);
    }

    @Scheduled(cron = "0 5 * * * *")
    @Transactional
    public void deleteExpired() {
        List<User> expired = userRepository.findByGuestExpiresAtBefore(clock.instant());
        expired.forEach(u -> userRepository.deleteWithEverything(u.getId()));
        if (!expired.isEmpty()) log.info("Deleted {} expired guest accounts", expired.size());
    }

    // ---- Sample data: two weeks of a realistic beginner-intermediate lifter ----

    private void seed(Long userId, ZoneId zone) {
        profileService.saveProfile(userId, new ProfileRequest("Guest", 21, new BigDecimal("175"), new BigDecimal("74"),
                Sex.MALE, Goal.MUSCLE_BUILDING, ActivityLevel.MODERATELY_ACTIVE, Experience.INTERMEDIATE, 4,
                DietaryPreference.NONE, null));
        LocalDate today = LocalDate.now(clock.withZone(zone));

        long bench = exercise("Barbell bench press"), squat = exercise("Barbell back squat"), row = exercise("Barbell row"),
                press = exercise("Overhead press"), pull = exercise("Pull-up"), dead = exercise("Deadlift"),
                curl = exercise("Dumbbell curl"), pushdown = exercise("Triceps pushdown");
        planService.create(userId, new PlanRequest("Upper / lower split", "Sample plan for guest mode", PlanSource.TEMPLATE, true, List.of(
                new PlanRequest.Day(DayOfWeek.MONDAY, List.of(item(bench, "6-8"), item(row, "8-10"), item(curl, "10-12"))),
                new PlanRequest.Day(DayOfWeek.TUESDAY, List.of(item(squat, "5-8"), item(dead, "5"))),
                new PlanRequest.Day(DayOfWeek.THURSDAY, List.of(item(press, "6-8"), item(pull, "6-10"), item(pushdown, "10-12"))),
                new PlanRequest.Day(DayOfWeek.SATURDAY, List.of(item(squat, "8-10"), item(bench, "8-10"))))));

        // Upper and lower days, with the weights slowly going up (personal records).
        int[] daysAgo = {13, 11, 9, 7, 5, 3, 1};
        for (int i = 0; i < daysAgo.length; i++) {
            LocalDate date = today.minusDays(daysAgo[i]);
            double step = i * 2.5;
            List<WorkoutRequest.Item> items = i % 2 == 0
                    ? List.of(set(bench, 3, 8, 50 + step), set(row, 3, 10, 45 + step), set(curl, 3, 12, 10))
                    : List.of(set(squat, 3, 6, 70 + step), set(dead, 2, 5, 90 + step), set(press, 3, 8, 30 + i));
            workoutService.create(userId, new WorkoutRequest(i % 2 == 0 ? "Upper body" : "Lower body", date, 55 + i, null, items));
        }

        long oats = food("Oats, dry"), milk = food("Milk, toned"), banana = food("Banana"), rice = food("White rice, cooked"),
                dal = food("Dal (toor / moong), cooked"), chicken = food("Chicken breast, cooked"), paneer = food("Paneer"),
                roti = food("Roti / chapati (whole wheat)"), egg = food("Egg, whole, boiled"), whey = food("Whey protein powder"),
                curd = food("Curd / plain yogurt"), almonds = food("Almonds");
        for (int d = 13; d >= 0; d--) {
            LocalDate date = today.minusDays(d);
            if (d % 6 == 4) continue; // a couple of days without food logs, like real life
            eat(userId, oats, MealType.BREAKFAST, 1, at(date, 8, zone));
            eat(userId, milk, MealType.BREAKFAST, 1, at(date, 8, zone));
            eat(userId, banana, MealType.BREAKFAST, 1, at(date, 8, zone));
            if (d == 0) break; // today: just breakfast so far
            eat(userId, rice, MealType.LUNCH, 1.5, at(date, 13, zone));
            eat(userId, dal, MealType.LUNCH, 1, at(date, 13, zone));
            eat(userId, d % 2 == 0 ? chicken : paneer, MealType.LUNCH, 1, at(date, 13, zone));
            eat(userId, d % 3 == 0 ? whey : egg, MealType.SNACK, d % 3 == 0 ? 1 : 2, at(date, 17, zone));
            eat(userId, almonds, MealType.SNACK, 1, at(date, 17, zone));
            eat(userId, roti, MealType.DINNER, 3, at(date, 20, zone));
            eat(userId, d % 2 == 0 ? paneer : chicken, MealType.DINNER, 1, at(date, 20, zone));
            eat(userId, curd, MealType.DINNER, 1, at(date, 20, zone));
        }

        for (int d = 13; d >= 0; d--) {
            LocalDate date = today.minusDays(d);
            int glasses = d == 0 ? 2 : 5 + (d % 4);
            for (int g = 0; g < glasses; g++) {
                hydrationService.add(userId, new WaterEntryRequest(d % 2 == 0 ? 500 : 400, at(date, 8 + g * 2, zone)));
            }
        }

        double[] weights = {75.2, 75.0, 74.8, 74.9, 74.5, 74.3};
        for (int i = 0; i < weights.length; i++) {
            progressService.create(userId, new ProgressRequest(today.minusDays(12 - i * 2L), BigDecimal.valueOf(weights[i]),
                    i == 0 ? new BigDecimal("84") : null, null, null, null, null));
        }
    }

    private Instant at(LocalDate date, int hour, ZoneId zone) {
        Instant t = date.atTime(Math.min(hour, 23), 0).atZone(zone).toInstant();
        Instant now = clock.instant();
        return t.isAfter(now) ? now.minusSeconds(60) : t;
    }

    private void eat(Long userId, long foodId, MealType meal, double servings, Instant when) {
        nutritionService.create(userId, new FoodEntryRequest(foodId, null, meal, BigDecimal.valueOf(servings), null, null, null, null, when));
    }

    private long food(String name) {
        return nutritionService.searchFoods(name).stream().filter(f -> f.name().equals(name)).findFirst()
                .or(() -> nutritionService.searchFoods(name).stream().findFirst())
                .orElseThrow(() -> new IllegalStateException("Sample food missing: " + name)).id();
    }

    private long exercise(String name) {
        return workoutService.exercises(null, name).stream().filter(e -> e.name().equals(name)).findFirst()
                .or(() -> workoutService.exercises(null, name).stream().findFirst())
                .orElseThrow(() -> new IllegalStateException("Sample exercise missing: " + name)).id();
    }

    private static PlanRequest.Item item(long exerciseId, String reps) {
        return new PlanRequest.Item(exerciseId, 3, reps, null, 90);
    }

    private static WorkoutRequest.Item set(long exerciseId, int sets, int reps, double kg) {
        return new WorkoutRequest.Item(exerciseId, sets, reps, BigDecimal.valueOf(kg), null);
    }
}
