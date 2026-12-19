package com.liftr.hydration;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface WaterEntryRepository extends JpaRepository<WaterEntry, Long> {

    Optional<WaterEntry> findByIdAndUserId(Long id, Long userId);

    List<WaterEntry> findByUserIdAndConsumedAtGreaterThanEqualAndConsumedAtLessThanOrderByConsumedAtAsc(
            Long userId, Instant from, Instant to);

    List<WaterEntry> findByUserIdOrderByConsumedAtAsc(Long userId);

}
