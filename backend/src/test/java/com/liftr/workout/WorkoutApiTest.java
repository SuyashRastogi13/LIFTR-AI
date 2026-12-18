package com.liftr.workout;

import com.liftr.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class WorkoutApiTest extends IntegrationTest {

    private long exerciseId(String token, String name) throws Exception {
        String body = mvc.perform(auth(get("/api/exercises").param("query", name), token))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get(0).get("id").asLong();
    }

    private long logWorkout(String token, String date, long exerciseId, int reps, double weight) throws Exception {
        String body = mvc.perform(withJson(auth(post("/api/workouts"), token), Map.of(
                        "name", "Push day", "workoutDate", date, "durationMin", 60,
                        "exercises", List.of(Map.of("exerciseId", exerciseId, "sets", 3, "reps", reps, "weightKg", weight)))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    @Test
    void exerciseLibraryFiltersByMuscleGroup() throws Exception {
        String token = registerUser();
        mvc.perform(auth(get("/api/exercises").param("muscleGroup", "CHEST"), token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].muscleGroup").value("CHEST"));
        mvc.perform(auth(get("/api/exercises"), token))
                .andExpect(jsonPath("$.length()").value(45));
    }

    @Test
    void createWorkoutReturnsExercisesAndVolume() throws Exception {
        String token = registerUser();
        long bench = exerciseId(token, "Barbell bench press");
        long pushup = exerciseId(token, "Push-up");

        mvc.perform(withJson(auth(post("/api/workouts"), token), Map.of(
                        "name", "Chest", "workoutDate", "2026-12-15", "durationMin", 50,
                        "exercises", List.of(
                                Map.of("exerciseId", bench, "sets", 3, "reps", 8, "weightKg", 60),
                                Map.of("exerciseId", pushup, "sets", 2, "reps", 15)))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exercises.length()").value(2))
                .andExpect(jsonPath("$.exercises[0].exerciseName").value("Barbell bench press"))
                .andExpect(jsonPath("$.totalVolumeKg").value(1440.0));   // 3 x 8 x 60
    }

    @Test
    void workoutNeedsAtLeastOneValidExercise() throws Exception {
        String token = registerUser();
        mvc.perform(withJson(auth(post("/api/workouts"), token),
                        Map.of("name", "Empty", "workoutDate", "2026-12-15", "exercises", List.of())))
                .andExpect(status().isBadRequest());
        mvc.perform(withJson(auth(post("/api/workouts"), token), Map.of("name", "Bad", "workoutDate", "2026-12-15",
                        "exercises", List.of(Map.of("exerciseId", 999999, "sets", 3, "reps", 8)))))
                .andExpect(status().isNotFound());
        mvc.perform(withJson(auth(post("/api/workouts"), token), Map.of("name", "Silly", "workoutDate", "2026-12-15",
                        "exercises", List.of(Map.of("exerciseId", exerciseId(token, "Plank"), "sets", 50, "reps", 8)))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateReplacesExercisesAndHistoryIsPaginated() throws Exception {
        String token = registerUser();
        long squat = exerciseId(token, "Barbell back squat");
        long id = logWorkout(token, "2026-12-10", squat, 5, 80);
        logWorkout(token, "2026-12-12", squat, 5, 85);

        mvc.perform(withJson(auth(put("/api/workouts/" + id), token), Map.of(
                        "name", "Leg day", "workoutDate", "2026-12-10",
                        "exercises", List.of(Map.of("exerciseId", squat, "sets", 5, "reps", 5, "weightKg", 82.5)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Leg day"))
                .andExpect(jsonPath("$.exercises[0].weightKg").value(82.5));

        mvc.perform(auth(get("/api/workouts").param("size", "1"), token))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].workoutDate").value("2026-12-12"))
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));

        mvc.perform(auth(get("/api/workouts/exercises/" + squat + "/history"), token))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].weightKg").value(85.0));
    }

    @Test
    void personalRecordIsTheHeaviestWeight() throws Exception {
        String token = registerUser();
        long bench = exerciseId(token, "Barbell bench press");
        logWorkout(token, "2026-12-01", bench, 8, 60);
        logWorkout(token, "2026-12-05", bench, 3, 70);
        logWorkout(token, "2026-12-09", bench, 10, 65);

        mvc.perform(auth(get("/api/workouts/personal-records"), token))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].weightKg").value(70.0))
                .andExpect(jsonPath("$[0].reps").value(3))
                .andExpect(jsonPath("$[0].achievedOn").value("2026-12-05"));
    }

    @Test
    void statsCountWorkoutsPerWeekAndTheStreak() throws Exception {
        String token = registerUser();
        long plank = exerciseId(token, "Plank");
        LocalDate monday = LocalDate.now(ZoneOffset.UTC).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        logWorkout(token, monday.toString(), plank, 1, 0);
        logWorkout(token, monday.minusWeeks(1).toString(), plank, 1, 0);
        logWorkout(token, monday.minusWeeks(1).plusDays(2).toString(), plank, 1, 0);
        logWorkout(token, monday.minusWeeks(3).toString(), plank, 1, 0);   // gap at week -2 ends the streak

        mvc.perform(auth(get("/api/workouts/stats").param("weeks", "4"), token).header("X-Timezone", "UTC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeks.length()").value(4))
                .andExpect(jsonPath("$.weeks[3].workouts").value(1))
                .andExpect(jsonPath("$.weeks[2].workouts").value(2))
                .andExpect(jsonPath("$.workoutsThisWeek").value(1))
                .andExpect(jsonPath("$.streakWeeks").value(2))
                .andExpect(jsonPath("$.totalWorkouts").value(4));
    }

    @Test
    void usersCannotSeeOrChangeOthersWorkouts() throws Exception {
        String owner = registerUser();
        String intruder = registerUser();
        long plank = exerciseId(owner, "Plank");
        long id = logWorkout(owner, "2026-12-10", plank, 1, 0);

        mvc.perform(auth(get("/api/workouts/" + id), intruder)).andExpect(status().isNotFound());
        mvc.perform(auth(delete("/api/workouts/" + id), intruder)).andExpect(status().isNotFound());
        mvc.perform(auth(get("/api/workouts"), intruder)).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(auth(get("/api/workouts/" + id), owner)).andExpect(status().isOk());
    }
}
