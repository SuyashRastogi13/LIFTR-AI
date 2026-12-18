package com.liftr.progress;

import com.liftr.common.exception.ConflictException;
import com.liftr.common.exception.NotFoundException;
import com.liftr.progress.dto.ProgressHistoryResponse;
import com.liftr.progress.dto.ProgressRequest;
import com.liftr.progress.dto.ProgressResponse;
import com.liftr.user.UserProfileRepository;
import com.liftr.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProgressService {

    private static final String NOTE = "Weight and measurements show trends only. A change in weight alone "
            + "can't tell you whether you gained muscle or lost fat.";

    private final ProgressEntryRepository repository;
    private final UserRepository userRepository;
    private final UserProfileRepository profileRepository;

    @Transactional
    public ProgressResponse create(Long userId, ProgressRequest req) {
        if (repository.existsByUserIdAndEntryDate(userId, req.entryDate())) {
            throw new ConflictException("There's already an entry for " + req.entryDate() + ". Edit that one instead.");
        }
        ProgressEntry e = new ProgressEntry();
        e.setUser(userRepository.getReferenceById(userId));
        apply(e, req);
        repository.save(e);
        syncProfileWeight(userId);
        return ProgressResponse.from(e);
    }

    @Transactional
    public ProgressResponse update(Long userId, Long id, ProgressRequest req) {
        ProgressEntry e = findOwned(userId, id);
        if (repository.existsByUserIdAndEntryDateAndIdNot(userId, req.entryDate(), id)) {
            throw new ConflictException("There's already an entry for " + req.entryDate());
        }
        apply(e, req);
        repository.flush();
        syncProfileWeight(userId);
        return ProgressResponse.from(e);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        repository.delete(findOwned(userId, id));
        repository.flush();
        syncProfileWeight(userId);
    }

    @Transactional(readOnly = true)
    public ProgressHistoryResponse history(Long userId, ProgressRange range, LocalDate today) {
        List<ProgressEntry> entries = range == ProgressRange.ALL
                ? repository.findByUserIdOrderByEntryDateAsc(userId)
                : repository.findByUserIdAndEntryDateGreaterThanEqualOrderByEntryDateAsc(userId,
                        today.minusDays(range.days() - 1L));

        ProgressHistoryResponse.Summary summary;
        if (entries.isEmpty()) {
            summary = new ProgressHistoryResponse.Summary(null, null, null, null, null, null, 0, NOTE);
        } else {
            ProgressEntry first = entries.getFirst();
            ProgressEntry last = entries.getLast();
            summary = new ProgressHistoryResponse.Summary(first.getEntryDate(), last.getEntryDate(),
                    first.getWeightKg(), last.getWeightKg(), last.getWeightKg().subtract(first.getWeightKg()),
                    waistChange(entries), entries.size(), NOTE);
        }
        return new ProgressHistoryResponse(entries.stream().map(ProgressResponse::from).toList(), summary);
    }

    @Transactional(readOnly = true)
    public Optional<ProgressResponse> latest(Long userId) {
        return repository.findFirstByUserIdOrderByEntryDateDesc(userId).map(ProgressResponse::from);
    }

    // ---- helpers ----

    /** Keeps the profile's "current weight" equal to the newest entry. Targets are left as the user set them. */
    private void syncProfileWeight(Long userId) {
        repository.findFirstByUserIdOrderByEntryDateDesc(userId).ifPresent(latest ->
                profileRepository.findByUserId(userId).ifPresent(p -> p.setWeightKg(latest.getWeightKg())));
    }

    /** Waist change between the first and last entries that have a waist value. */
    private static BigDecimal waistChange(List<ProgressEntry> entries) {
        List<BigDecimal> waists = entries.stream().map(ProgressEntry::getWaistCm).filter(Objects::nonNull).toList();
        return waists.size() < 2 ? null : waists.getLast().subtract(waists.getFirst());
    }

    private ProgressEntry findOwned(Long userId, Long id) {
        return repository.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Progress entry not found"));
    }

    private static void apply(ProgressEntry e, ProgressRequest r) {
        e.setEntryDate(r.entryDate());
        e.setWeightKg(r.weightKg());
        e.setWaistCm(r.waistCm());
        e.setChestCm(r.chestCm());
        e.setArmCm(r.armCm());
        e.setHipCm(r.hipCm());
        e.setBodyFatPct(r.bodyFatPct());
    }
}
