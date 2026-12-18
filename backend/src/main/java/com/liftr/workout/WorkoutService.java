package com.liftr.workout;

import com.liftr.common.exception.NotFoundException;
import com.liftr.user.UserRepository;
import com.liftr.workout.dto.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WorkoutService {

    public static final int MAX_PAGE_SIZE = 50;
    public static final int MAX_STATS_WEEKS = 52;

    private final WorkoutRepository workoutRepository;
    private final WorkoutExerciseRepository workoutExerciseRepository;
    private final ExerciseRepository exerciseRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ExerciseResponse> exercises(MuscleGroup group, String query) {
        return exerciseRepository.search(group, query == null ? "" : query.trim())
                .stream().map(ExerciseResponse::from).toList();
    }

    @Transactional
    public WorkoutResponse create(Long userId, WorkoutRequest req) {
        return create(userId, req, null);
    }

    /** planId is set when the workout comes from "complete plan day". */
    @Transactional
    public WorkoutResponse create(Long userId, WorkoutRequest req, Long planId) {
        Workout w = new Workout();
        w.setUser(userRepository.getReferenceById(userId));
        w.setPlanId(planId);
        apply(w, req);
        return WorkoutResponse.from(workoutRepository.save(w));
    }

    @Transactional(readOnly = true)
    public WorkoutResponse get(Long userId, Long id) {
        return WorkoutResponse.from(findOwned(userId, id));
    }

    @Transactional
    public WorkoutResponse update(Long userId, Long id, WorkoutRequest req) {
        Workout w = findOwned(userId, id);
        apply(w, req);
        workoutRepository.flush();   // write now so generated ids appear in the response
        return WorkoutResponse.from(w);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        workoutRepository.delete(findOwned(userId, id));
    }

    @Transactional(readOnly = true)
    public PageResponse<WorkoutSummary> list(Long userId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageResponse.of(
                workoutRepository.findByUserIdOrderByWorkoutDateDescIdDesc(userId, PageRequest.of(Math.max(page, 0), safeSize)),
                w -> new WorkoutSummary(w.getId(), w.getName(), w.getWorkoutDate(), w.getDurationMin(),
                        w.getExercises().size(),
                        w.getExercises().stream().map(WorkoutExercise::volume).reduce(BigDecimal.ZERO, BigDecimal::add)));
    }

    @Transactional(readOnly = true)
    public List<ExerciseHistoryEntry> exerciseHistory(Long userId, Long exerciseId) {
        if (!exerciseRepository.existsById(exerciseId)) {
            throw new NotFoundException("Exercise not found");
        }
        return workoutExerciseRepository.history(userId, exerciseId).stream()
                .map(we -> new ExerciseHistoryEntry(we.getWorkout().getId(), we.getWorkout().getName(),
                        we.getWorkout().getWorkoutDate(), we.getSets(), we.getReps(), we.getWeightKg()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PersonalRecord> personalRecords(Long userId) {
        Comparator<WorkoutExercise> better = Comparator
                .comparing(WorkoutExercise::getWeightKg)
                .thenComparing(WorkoutExercise::getReps)
                .thenComparing(we -> we.getWorkout().getWorkoutDate(), Comparator.reverseOrder());

        Map<Long, WorkoutExercise> best = workoutExerciseRepository.weightedByUser(userId).stream()
                .collect(Collectors.toMap(we -> we.getExercise().getId(), we -> we,
                        (a, b) -> better.compare(a, b) >= 0 ? a : b));

        return best.values().stream()
                .map(we -> new PersonalRecord(we.getExercise().getId(), we.getExercise().getName(),
                        we.getExercise().getMuscleGroup(), we.getWeightKg(), we.getReps(), we.getWorkout().getWorkoutDate()))
                .sorted(Comparator.comparing(PersonalRecord::muscleGroup).thenComparing(PersonalRecord::exerciseName))
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkoutStats stats(Long userId, int weeks, LocalDate today) {
        int n = Math.min(Math.max(weeks, 1), MAX_STATS_WEEKS);
        LocalDate thisWeek = weekStart(today);
        LocalDate firstWeek = thisWeek.minusWeeks(n - 1L);

        Map<LocalDate, List<Workout>> byWeek = workoutRepository
                .findByUserIdAndWorkoutDateBetweenOrderByWorkoutDateAsc(userId, firstWeek, thisWeek.plusDays(6))
                .stream().collect(Collectors.groupingBy(w -> weekStart(w.getWorkoutDate())));

        List<WorkoutStats.Week> rows = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            LocalDate start = firstWeek.plusWeeks(i);
            List<Workout> list = byWeek.getOrDefault(start, List.of());
            int minutes = list.stream().mapToInt(w -> w.getDurationMin() == null ? 0 : w.getDurationMin()).sum();
            BigDecimal volume = list.stream().flatMap(w -> w.getExercises().stream())
                    .map(WorkoutExercise::volume).reduce(BigDecimal.ZERO, BigDecimal::add);
            rows.add(new WorkoutStats.Week(start, list.size(), minutes, volume));
        }

        long thisWeekCount = byWeek.getOrDefault(thisWeek, List.of()).size();
        return new WorkoutStats(rows, thisWeekCount, streakWeeks(userId, thisWeek), workoutRepository.countByUserId(userId));
    }

    /** Consecutive weeks with a workout, counting back from this week (this week counts once it has one). */
    private int streakWeeks(Long userId, LocalDate thisWeek) {
        Set<LocalDate> active = workoutRepository.findTop60ByUserIdOrderByWorkoutDateDesc(userId).stream()
                .map(w -> weekStart(w.getWorkoutDate())).collect(Collectors.toSet());
        LocalDate cursor = active.contains(thisWeek) ? thisWeek : thisWeek.minusWeeks(1);
        int streak = 0;
        while (active.contains(cursor)) {
            streak++;
            cursor = cursor.minusWeeks(1);
        }
        return streak;
    }

    private static LocalDate weekStart(LocalDate date) {
        return date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private Workout findOwned(Long userId, Long id) {
        return workoutRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Workout not found"));
    }

    private void apply(Workout w, WorkoutRequest req) {
        w.setName(req.name().trim());
        w.setWorkoutDate(req.workoutDate());
        w.setDurationMin(req.durationMin());
        w.setNotes(req.notes() == null || req.notes().isBlank() ? null : req.notes().trim());

        // Load all referenced exercises in one query instead of one per item.
        Set<Long> ids = req.exercises().stream().map(WorkoutRequest.Item::exerciseId).collect(Collectors.toSet());
        Map<Long, Exercise> found = exerciseRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Exercise::getId, e -> e));
        if (found.size() != ids.size()) {
            throw new NotFoundException("One or more exercises were not found");
        }

        List<WorkoutExercise> items = req.exercises().stream().map(item -> {
            WorkoutExercise we = new WorkoutExercise();
            we.setExercise(found.get(item.exerciseId()));
            we.setSets(item.sets());
            we.setReps(item.reps());
            we.setWeightKg(item.weightKg());
            we.setNotes(item.notes() == null || item.notes().isBlank() ? null : item.notes().trim());
            return we;
        }).toList();
        w.replaceExercises(items);
    }
}
