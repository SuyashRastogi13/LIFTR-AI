package com.liftr.nutrition;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FoodRepository extends JpaRepository<Food, Long> {

    /** Name contains the query; names that START with it come first ("paneer" lists Paneer before Palak paneer). */
    @Query("""
            SELECT f FROM Food f
            WHERE LOWER(f.name) LIKE LOWER(CONCAT('%', :q, '%'))
            ORDER BY CASE WHEN LOWER(f.name) LIKE LOWER(CONCAT(:q, '%')) THEN 0 ELSE 1 END, f.name
            """)
    List<Food> search(@Param("q") String query, Pageable pageable);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
