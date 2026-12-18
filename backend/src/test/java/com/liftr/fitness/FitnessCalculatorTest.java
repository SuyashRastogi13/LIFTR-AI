package com.liftr.fitness;

import com.liftr.user.ActivityLevel;
import com.liftr.user.Goal;
import com.liftr.user.Sex;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Plain unit tests: no Spring, no database. The calculator gets hand-made settings. */
class FitnessCalculatorTest {

    private final FitnessCalculator calc = new FitnessCalculator(new FitnessProperties(
            Map.of(ActivityLevel.SEDENTARY, 1.2, ActivityLevel.MODERATELY_ACTIVE, 1.55),
            Map.of(Goal.WEIGHT_LOSS, new FitnessProperties.GoalRule(-0.15, 500, 1.8),
                   Goal.WEIGHT_GAIN, new FitnessProperties.GoalRule(0.10, 400, 1.6),
                   Goal.GENERAL_FITNESS, new FitnessProperties.GoalRule(0.0, 0, 1.4)),
            0.25, 1500, 1200));

    @Test
    void bmiIsWeightOverHeightSquared() {
        assertThat(calc.bmi(80, 180)).isEqualTo(24.7);   // 80 / 1.8^2 = 24.69
    }

    @Test
    void bmiCategoriesFollowWhoCutoffs() {
        assertThat(calc.bmiCategory(18.4)).isEqualTo("Underweight");
        assertThat(calc.bmiCategory(18.5)).isEqualTo("Normal weight");
        assertThat(calc.bmiCategory(25.0)).isEqualTo("Overweight");
        assertThat(calc.bmiCategory(30.0)).isEqualTo("Obesity");
    }

    @Test
    void bmrUsesMifflinStJeorForMen() {
        // 10*80 + 6.25*180 - 5*25 + 5 = 1805
        assertThat(calc.bmr(Sex.MALE, 80, 180, 25)).isEqualTo(1805);
    }

    @Test
    void bmrUsesMifflinStJeorForWomen() {
        // 10*60 + 6.25*165 - 5*30 - 161 = 1320.25
        assertThat(calc.bmr(Sex.FEMALE, 60, 165, 30)).isEqualTo(1320);
    }

    @Test
    void tdeeMultipliesBmrByActivityFactor() {
        assertThat(calc.tdee(1805, ActivityLevel.MODERATELY_ACTIVE)).isEqualTo(2798);   // 1805 * 1.55
    }

    @Test
    void weightLossTargetIsAModerateDeficitWithMacros() {
        FitnessCalculator.Targets t = calc.targets(Sex.MALE, 80, 1805, 2798, Goal.WEIGHT_LOSS);
        assertThat(t.calories()).isEqualTo(2380);   // 2798 - 15%, rounded to 10
        assertThat(t.proteinG()).isEqualTo(144);    // 80 kg * 1.8
        assertThat(t.fatG()).isEqualTo(66);         // 25% of 2380 kcal / 9
        assertThat(t.carbsG()).isEqualTo(303);      // the remaining kcal / 4
    }

    @Test
    void deficitIsCappedForHighTdee() {
        FitnessCalculator.Targets t = calc.targets(Sex.MALE, 100, 2200, 4000, Goal.WEIGHT_LOSS);
        assertThat(t.calories()).isEqualTo(3500);   // 15% would be 600, capped at 500
    }

    @Test
    void calorieTargetNeverGoesBelowTheSafetyFloor() {
        FitnessCalculator.Targets t = calc.targets(Sex.FEMALE, 45, 927, 1112, Goal.WEIGHT_LOSS);
        assertThat(t.calories()).isEqualTo(1200);
    }

    @Test
    void generalFitnessKeepsMaintenanceCalories() {
        FitnessCalculator.Targets t = calc.targets(Sex.MALE, 70, 1700, 2500, Goal.GENERAL_FITNESS);
        assertThat(t.calories()).isEqualTo(2500);
    }
}
