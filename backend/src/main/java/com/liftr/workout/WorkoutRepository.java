package com.liftr.workout;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface WorkoutRepository extends JpaRepository<Workout, Long> {

    /** @EntityGraph loads the exercises in the same query, avoiding one extra query per workout (the "N+1" problem). */
    @EntityGraph(attributePaths = {"exercises", "exercises.exercise"})
    Optional<Workout> findByIdAndUserId(Long id, Long userId);

    Page<Workout> findByUserIdOrderByWorkoutDateDescIdDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"exercises"})
    List<Workout> findByUserIdAndWorkoutDateBetweenOrderByWorkoutDateAsc(Long userId, LocalDate from, LocalDate to);

    long countByUserIdAndWorkoutDateBetween(Long userId, LocalDate from, LocalDate to);

    long countByUserId(Long userId);

    /** Latest workout date, used for the training streak. */
    List<Workout> findTop60ByUserIdOrderByWorkoutDateDesc(Long userId);

    List<Workout> findByUserIdOrderByWorkoutDateAscIdAsc(Long userId);

}
