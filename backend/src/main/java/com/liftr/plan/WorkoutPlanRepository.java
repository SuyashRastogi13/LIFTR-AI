package com.liftr.plan;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WorkoutPlanRepository extends JpaRepository<WorkoutPlan, Long> {

    @EntityGraph(attributePaths = {"exercises", "exercises.exercise"})
    Optional<WorkoutPlan> findByIdAndUserId(Long id, Long userId);

    List<WorkoutPlan> findByUserIdOrderByActiveDescUpdatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"exercises", "exercises.exercise"})
    Optional<WorkoutPlan> findFirstByUserIdAndActiveTrue(Long userId);
}
