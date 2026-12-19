package com.liftr.admin;

import com.liftr.admin.dto.AdminDtos.AdminUserResponse;
import com.liftr.admin.dto.AdminDtos.FoodRequest;
import com.liftr.admin.dto.AdminDtos.StatsResponse;
import com.liftr.common.exception.BadRequestException;
import com.liftr.common.exception.ConflictException;
import com.liftr.common.exception.NotFoundException;
import com.liftr.hydration.WaterEntryRepository;
import com.liftr.nutrition.Food;
import com.liftr.nutrition.FoodEntryRepository;
import com.liftr.nutrition.FoodRepository;
import com.liftr.nutrition.dto.FoodResponse;
import com.liftr.user.Role;
import com.liftr.user.User;
import com.liftr.user.UserProfileRepository;
import com.liftr.user.UserRepository;
import com.liftr.workout.WorkoutRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

/**
 * Admin features. SecurityConfig already limits /api/admin/** to tokens with the
 * ADMIN role; every method here also checks the database, so an admin who has
 * been demoted loses access immediately rather than when their token expires.
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;
    private final FoodRepository foodRepository;
    private final FoodEntryRepository foodEntryRepository;
    private final WorkoutRepository workoutRepository;
    private final WaterEntryRepository waterEntryRepository;
    private final Clock clock;

    @Transactional(readOnly = true)
    public StatsResponse stats(Long adminId) {
        requireAdmin(adminId);
        return new StatsResponse(userRepository.countByGuestExpiresAtIsNull(), userRepository.countByRole(Role.ADMIN),
                userRepository.countByGuestExpiresAtIsNullAndCreatedAtAfter(clock.instant().minus(Duration.ofDays(7))),
                foodEntryRepository.count(), workoutRepository.count(), waterEntryRepository.count(),
                foodRepository.count());
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> users(Long adminId) {
        requireAdmin(adminId);
        return userRepository.findTop200ByGuestExpiresAtIsNullOrderByCreatedAtDesc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AdminUserResponse setRole(Long adminId, Long userId, Role role) {
        requireAdmin(adminId);
        if (adminId.equals(userId)) {
            // Stops the last admin from locking everyone out by accident.
            throw new BadRequestException("You can't change your own role.");
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        user.setRole(role);
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public List<FoodResponse> foods(Long adminId, String query) {
        requireAdmin(adminId);
        String q = query == null ? "" : query.trim();
        List<Food> foods = q.isEmpty()
                ? foodRepository.findAll(PageRequest.of(0, 100, Sort.by("name"))).getContent()
                : foodRepository.search(q, PageRequest.of(0, 100));
        return foods.stream().map(FoodResponse::from).toList();
    }

    @Transactional
    public FoodResponse createFood(Long adminId, FoodRequest req) {
        requireAdmin(adminId);
        if (foodRepository.existsByNameIgnoreCase(req.name().trim())) {
            throw new ConflictException("A food with this name already exists");
        }
        Food food = new Food();
        apply(food, req);
        return FoodResponse.from(foodRepository.save(food));
    }

    @Transactional
    public FoodResponse updateFood(Long adminId, Long foodId, FoodRequest req) {
        requireAdmin(adminId);
        Food food = foodRepository.findById(foodId).orElseThrow(() -> new NotFoundException("Food not found"));
        if (foodRepository.existsByNameIgnoreCaseAndIdNot(req.name().trim(), foodId)) {
            throw new ConflictException("A food with this name already exists");
        }
        apply(food, req);
        return FoodResponse.from(food);
    }

    /** Past log entries keep their copied values (their food_id becomes empty), so history doesn't change. */
    @Transactional
    public void deleteFood(Long adminId, Long foodId) {
        requireAdmin(adminId);
        Food food = foodRepository.findById(foodId).orElseThrow(() -> new NotFoundException("Food not found"));
        foodRepository.delete(food);
    }

    private void requireAdmin(Long userId) {
        boolean admin = userRepository.findById(userId).map(u -> u.getRole() == Role.ADMIN).orElse(false);
        if (!admin) {
            throw new AccessDeniedException("Admins only");
        }
    }

    private AdminUserResponse toResponse(User u) {
        return new AdminUserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole(),
                profileRepository.findByUserId(u.getId()).isPresent(), u.getCreatedAt());
    }

    private static void apply(Food food, FoodRequest req) {
        food.setName(req.name().trim());
        food.setServingDesc(req.servingDesc().trim());
        food.setCalories(req.calories());
        food.setProteinG(req.proteinG());
        food.setCarbsG(req.carbsG());
        food.setFatG(req.fatG());
    }
}
