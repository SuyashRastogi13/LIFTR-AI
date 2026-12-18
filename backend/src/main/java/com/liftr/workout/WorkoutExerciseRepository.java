package com.liftr.workout;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface WorkoutExerciseRepository extends JpaRepository<WorkoutExercise, Long> {

    /** Every time this user did this exercise, newest first. JOIN FETCH loads the workout in the same query. */
    @Query("""
            SELECT we FROM WorkoutExercise we JOIN FETCH we.workout w
            WHERE w.user.id = :userId AND we.exercise.id = :exerciseId
            ORDER BY w.workoutDate DESC, w.id DESC
            """)
    List<WorkoutExercise> history(@Param("userId") Long userId, @Param("exerciseId") Long exerciseId);

    /** All weighted sets for a user, for personal records. */
    @Query("""
            SELECT we FROM WorkoutExercise we JOIN FETCH we.workout w JOIN FETCH we.exercise e
            WHERE w.user.id = :userId AND we.weightKg IS NOT NULL AND we.weightKg > 0
            """)
    List<WorkoutExercise> weightedByUser(@Param("userId") Long userId);
}
