package com.liftr.user;

import com.liftr.common.exception.NotFoundException;
import com.liftr.fitness.FitnessService;
import com.liftr.user.dto.ProfileRequest;
import com.liftr.user.dto.ProfileResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserProfileRepository profileRepository;
    private final UserService userService;
    private final FitnessService fitnessService;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(Long userId) {
        UserProfile profile = findProfile(userId);
        return ProfileResponse.from(profile, profile.getUser().getFullName());
    }

    /**
     * Creates the profile on first call (onboarding), updates it afterwards.
     * Targets are recalculated from the new details each time; the user can
     * still adjust them afterwards through PUT /api/fitness/targets.
     */
    @Transactional
    public ProfileResponse saveProfile(Long userId, ProfileRequest req) {
        User user = userService.getUser(userId);
        user.setFullName(req.fullName().trim());

        UserProfile profile = profileRepository.findByUserId(userId).orElseGet(() -> {
            UserProfile p = new UserProfile();
            p.setUser(user);
            return p;
        });
        profile.setAge(req.age());
        profile.setHeightCm(req.heightCm());
        profile.setWeightKg(req.weightKg());
        profile.setSex(req.sex());
        profile.setGoal(req.goal());
        profile.setActivityLevel(req.activityLevel());
        profile.setExperience(req.experience());
        profile.setWorkoutDays(req.workoutDays());
        profile.setDietaryPreference(req.dietaryPreference() == null ? DietaryPreference.NONE : req.dietaryPreference());
        profile.setDietaryRestrictions(blankToNull(req.dietaryRestrictions()));

        fitnessService.applySuggestedTargets(profile);
        profileRepository.save(profile);
        return ProfileResponse.from(profile, user.getFullName());
    }

    public UserProfile findProfile(Long userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Complete your fitness profile first"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
