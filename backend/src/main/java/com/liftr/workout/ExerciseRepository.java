package com.liftr.workout;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    /** Both filters are optional: null means "any". */
    @Query("""
            SELECT e FROM Exercise e
            WHERE (:group IS NULL OR e.muscleGroup = :group)
              AND (:q = '' OR LOWER(e.name) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY e.muscleGroup, e.name
            """)
    List<Exercise> search(@Param("group") MuscleGroup group, @Param("q") String query);
}
