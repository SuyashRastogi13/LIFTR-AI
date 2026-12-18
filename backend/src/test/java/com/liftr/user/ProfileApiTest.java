package com.liftr.user;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProfileApiTest extends IntegrationTest {

    @Test
    void calculationsNeedAProfileFirst() throws Exception {
        String token = registerUser();
        mvc.perform(auth(get("/api/fitness/calculations"), token)).andExpect(status().isNotFound());
    }

    @Test
    void savingProfileSetsSuggestedTargets() throws Exception {
        String token = registerUserWithProfile();

        mvc.perform(auth(get("/api/users/me"), token))
                .andExpect(jsonPath("$.profileCompleted").value(true));

        mvc.perform(auth(get("/api/fitness/calculations"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bmi").value(24.7))
                .andExpect(jsonPath("$.bmiCategory").value("Normal weight"))
                .andExpect(jsonPath("$.bmr").value(1805))
                .andExpect(jsonPath("$.tdee").value(2798))
                .andExpect(jsonPath("$.notes").isArray());

        mvc.perform(auth(get("/api/fitness/targets"), token))
                .andExpect(jsonPath("$.calories").value(2380))
                .andExpect(jsonPath("$.proteinG").value(144))
                .andExpect(jsonPath("$.waterMl").value(2500));
    }

    @Test
    void userCanOverrideTargetsWithinSafeBounds() throws Exception {
        String token = registerUserWithProfile();

        mvc.perform(withJson(auth(put("/api/fitness/targets"), token),
                        Map.of("calories", 2200, "proteinG", 150, "carbsG", 250, "fatG", 70, "waterMl", 3000)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calories").value(2200))
                .andExpect(jsonPath("$.suggestedCalories").value(2380));

        mvc.perform(withJson(auth(put("/api/fitness/targets"), token),
                        Map.of("calories", 600, "proteinG", 150, "carbsG", 250, "fatG", 70, "waterMl", 3000)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.calories").exists());
    }

    @Test
    void profileRejectsUnrealisticValues() throws Exception {
        String token = registerUser();
        mvc.perform(withJson(auth(put("/api/users/profile"), token),
                        Map.of("fullName", "X", "age", 8, "heightCm", 180, "weightKg", 80, "sex", "MALE",
                                "goal", "WEIGHT_LOSS", "activityLevel", "SEDENTARY", "experience", "BEGINNER",
                                "workoutDays", 9)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.age").exists())
                .andExpect(jsonPath("$.fields.workoutDays").exists());
    }
}
