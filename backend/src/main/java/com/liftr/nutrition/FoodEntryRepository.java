package com.liftr.nutrition;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface FoodEntryRepository extends JpaRepository<FoodEntry, Long> {

    /** Ownership check built into the query: someone else's entry simply isn't found. */
    Optional<FoodEntry> findByIdAndUserId(Long id, Long userId);

    /** Entries in [from, to). */
    List<FoodEntry> findByUserIdAndConsumedAtGreaterThanEqualAndConsumedAtLessThanOrderByConsumedAtAsc(
            Long userId, Instant from, Instant to);

    /** Everything the user ever logged, for the data export. */
    List<FoodEntry> findByUserIdOrderByConsumedAtAsc(Long userId);

}
