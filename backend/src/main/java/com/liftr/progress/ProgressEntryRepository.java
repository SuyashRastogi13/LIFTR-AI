package com.liftr.progress;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ProgressEntryRepository extends JpaRepository<ProgressEntry, Long> {

    Optional<ProgressEntry> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndEntryDate(Long userId, LocalDate date);

    boolean existsByUserIdAndEntryDateAndIdNot(Long userId, LocalDate date, Long id);

    List<ProgressEntry> findByUserIdAndEntryDateGreaterThanEqualOrderByEntryDateAsc(Long userId, LocalDate from);

    List<ProgressEntry> findByUserIdOrderByEntryDateAsc(Long userId);

    Optional<ProgressEntry> findFirstByUserIdOrderByEntryDateDesc(Long userId);

    List<ProgressEntry> findByUserIdAndEntryDateBetweenOrderByEntryDateAsc(Long userId, LocalDate from, LocalDate to);
}
