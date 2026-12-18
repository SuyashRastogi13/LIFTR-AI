package com.liftr.plan;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkoutPlanRepository extends JpaRepository<WorkoutPlan, Long> {

    @EntityGraph(attributePaths = {"exercises", "exercises.exercise"})
    Optional<WorkoutPlan> findByIdAndUserId(Long id, Long userId);

    List<WorkoutPlan> findByUserIdOrderByActiveDescUpdatedAtDesc(Long userId);

    /**
     * The service keeps at most one active plan per user, so this is 0 or 1 rows.
     * It returns a List (not "findFirst") because a row limit plus a fetched
     * collection makes Hibernate load everything and trim in memory.
     */
    @EntityGraph(attributePaths = {"exercises", "exercises.exercise"})
    List<WorkoutPlan> findByUserIdAndActiveTrue(Long userId);
}
