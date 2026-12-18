package com.liftr.fitness;

import com.liftr.common.exception.NotFoundException;
import com.liftr.fitness.dto.CalculationsResponse;
import com.liftr.fitness.dto.TargetsResponse;
import com.liftr.fitness.dto.UpdateTargetsRequest;
import com.liftr.user.UserProfile;
import com.liftr.user.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FitnessService {

    private static final List<String> NOTES = List.of(
            "BMI is a screening measure. It doesn't tell muscle from fat, so it isn't a full picture of health or body composition.",
            "BMR uses the Mifflin-St Jeor equation and TDEE multiplies it by an activity factor. Both are estimates; real needs vary by person.",
            "Targets are a starting point. Adjust them based on how your weight and energy change over 2 to 3 weeks.");

    private final FitnessCalculator calculator;
    private final UserProfileRepository profileRepository;

    @Transactional(readOnly = true)
    public CalculationsResponse calculations(Long userId) {
        UserProfile p = profile(userId);
        double weight = p.getWeightKg().doubleValue();
        double height = p.getHeightCm().doubleValue();
        double bmi = calculator.bmi(weight, height);
        int bmr = calculator.bmr(p.getSex(), weight, height, p.getAge());
        return new CalculationsResponse(bmi, calculator.bmiCategory(bmi), bmr,
                calculator.activityFactor(p.getActivityLevel()), calculator.tdee(bmr, p.getActivityLevel()), NOTES);
    }

    @Transactional(readOnly = true)
    public TargetsResponse targets(Long userId) {
        return toTargets(profile(userId));
    }

    @Transactional
    public TargetsResponse updateTargets(Long userId, UpdateTargetsRequest req) {
        UserProfile p = profile(userId);
        p.setCalorieTarget(req.calories());
        p.setProteinTargetG(req.proteinG());
        p.setCarbsTargetG(req.carbsG());
        p.setFatTargetG(req.fatG());
        p.setWaterGoalMl(req.waterMl());
        return toTargets(p);
    }

    /** Fills the profile's nutrition targets with the calculator's suggestion. */
    public void applySuggestedTargets(UserProfile p) {
        FitnessCalculator.Targets t = suggest(p);
        p.setCalorieTarget(t.calories());
        p.setProteinTargetG(t.proteinG());
        p.setCarbsTargetG(t.carbsG());
        p.setFatTargetG(t.fatG());
    }

    private FitnessCalculator.Targets suggest(UserProfile p) {
        double weight = p.getWeightKg().doubleValue();
        int bmr = calculator.bmr(p.getSex(), weight, p.getHeightCm().doubleValue(), p.getAge());
        int tdee = calculator.tdee(bmr, p.getActivityLevel());
        return calculator.targets(p.getSex(), weight, bmr, tdee, p.getGoal());
    }

    private TargetsResponse toTargets(UserProfile p) {
        FitnessCalculator.Targets s = suggest(p);
        return new TargetsResponse(p.getCalorieTarget(), p.getProteinTargetG(), p.getCarbsTargetG(), p.getFatTargetG(),
                p.getWaterGoalMl(), s.calories(), s.proteinG(), s.carbsG(), s.fatG());
    }

    private UserProfile profile(Long userId) {
        return profileRepository.findByUserId(userId)
                .orElseThrow(() -> new NotFoundException("Complete your fitness profile first"));
    }
}
