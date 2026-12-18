package com.liftr.plan;

import com.liftr.common.exception.BadRequestException;
import com.liftr.common.exception.NotFoundException;
import com.liftr.plan.dto.PlanRequest;
import com.liftr.plan.dto.PlanResponse;
import com.liftr.plan.dto.PlanSummary;
import com.liftr.user.UserRepository;
import com.liftr.workout.Exercise;
import com.liftr.workout.ExerciseRepository;
import com.liftr.workout.WorkoutService;
import com.liftr.workout.dto.WorkoutRequest;
import com.liftr.workout.dto.WorkoutResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PlanService {

    private final WorkoutPlanRepository planRepository;
    private final ExerciseRepository exerciseRepository;
    private final UserRepository userRepository;
    private final WorkoutService workoutService;
    private final PlanTemplates templates;

    @Transactional(readOnly = true)
    public List<PlanResponse> templates() {
        return templates.all();
    }

    @Transactional(readOnly = true)
    public List<PlanSummary> list(Long userId) {
        return planRepository.findByUserIdOrderByActiveDescUpdatedAtDesc(userId).stream()
                .map(p -> new PlanSummary(p.getId(), p.getName(), p.getSource(), p.isActive(),
                        (int) p.getExercises().stream().map(PlanExercise::getDayOfWeek).distinct().count(),
                        p.getExercises().size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PlanResponse get(Long userId, Long id) {
        return PlanResponse.from(findOwned(userId, id));
    }

    /** The active plan, if any. Used by the dashboard's "today's workout". */
    @Transactional(readOnly = true)
    public Optional<PlanResponse> active(Long userId) {
        return planRepository.findByUserIdAndActiveTrue(userId).stream().findFirst().map(PlanResponse::from);
    }

    @Transactional
    public PlanResponse create(Long userId, PlanRequest req) {
        WorkoutPlan plan = new WorkoutPlan();
        plan.setUser(userRepository.getReferenceById(userId));
        apply(plan, req);
        planRepository.save(plan);
        afterSave(userId, plan);
        return PlanResponse.from(plan);
    }

    @Transactional
    public PlanResponse update(Long userId, Long id, PlanRequest req) {
        WorkoutPlan plan = findOwned(userId, id);
        apply(plan, req);
        planRepository.flush();
        afterSave(userId, plan);
        return PlanResponse.from(plan);
    }

    @Transactional
    public void delete(Long userId, Long id) {
        planRepository.delete(findOwned(userId, id));
    }

    /**
     * "Mark as completed": logs the plan's exercises for that day as a real workout.
     * For a rep range like "8-12" the lower number is logged; the user can edit the workout afterwards.
     */
    @Transactional
    public WorkoutResponse completeDay(Long userId, Long planId, DayOfWeek day, LocalDate date) {
        WorkoutPlan plan = findOwned(userId, planId);
        List<WorkoutRequest.Item> items = plan.getExercises().stream()
                .filter(pe -> pe.getDayOfWeek() == day)
                .sorted(Comparator.comparing(PlanExercise::getPosition))
                .map(pe -> new WorkoutRequest.Item(pe.getExercise().getId(), pe.getSets(), firstNumber(pe.getReps()),
                        pe.getTargetWeightKg(), null))
                .toList();
        if (items.isEmpty()) {
            throw new BadRequestException("This plan has no exercises on " + day);
        }
        String name = plan.getName() + " (" + day.name().charAt(0) + day.name().substring(1).toLowerCase(Locale.ROOT) + ")";
        return workoutService.create(userId, new WorkoutRequest(name, date, null, null, items), plan.getId());
    }

    // ---- helpers ----

    private void afterSave(Long userId, WorkoutPlan plan) {
        // Only one plan can be active: switch off the user's other plans.
        if (plan.isActive()) {
            planRepository.findByUserIdOrderByActiveDescUpdatedAtDesc(userId).stream()
                    .filter(other -> other.isActive() && !other.getId().equals(plan.getId()))
                    .forEach(other -> other.setActive(false));
        }
    }

    private WorkoutPlan findOwned(Long userId, Long id) {
        return planRepository.findByIdAndUserId(id, userId).orElseThrow(() -> new NotFoundException("Plan not found"));
    }

    private void apply(WorkoutPlan plan, PlanRequest req) {
        Set<DayOfWeek> seen = new HashSet<>();
        for (PlanRequest.Day d : req.days()) {
            if (!seen.add(d.dayOfWeek())) {
                throw new BadRequestException(d.dayOfWeek() + " appears more than once");
            }
        }

        Set<Long> ids = req.days().stream().flatMap(d -> d.exercises().stream())
                .map(PlanRequest.Item::exerciseId).collect(Collectors.toSet());
        Map<Long, Exercise> found = exerciseRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Exercise::getId, e -> e));
        if (found.size() != ids.size()) {
            throw new NotFoundException("One or more exercises were not found");
        }

        plan.setName(req.name().trim());
        plan.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        plan.setSource(req.source() == null ? PlanSource.CUSTOM : req.source());
        plan.setActive(req.active());

        List<PlanExercise> items = new ArrayList<>();
        for (PlanRequest.Day d : req.days()) {
            for (int i = 0; i < d.exercises().size(); i++) {
                PlanRequest.Item it = d.exercises().get(i);
                if (rangeIsBackwards(it.reps())) {
                    throw new BadRequestException("Rep range '" + it.reps() + "' must go from low to high");
                }
                PlanExercise pe = new PlanExercise();
                pe.setDayOfWeek(d.dayOfWeek());
                pe.setPosition(i);
                pe.setExercise(found.get(it.exerciseId()));
                pe.setSets(it.sets());
                pe.setReps(it.reps());
                pe.setTargetWeightKg(it.targetWeightKg());
                pe.setRestSeconds(it.restSeconds());
                items.add(pe);
            }
        }
        plan.replaceExercises(items);
    }

    private static int firstNumber(String reps) {
        return Integer.parseInt(reps.split("-")[0]);
    }

    private static boolean rangeIsBackwards(String reps) {
        String[] parts = reps.split("-");
        return parts.length == 2 && Integer.parseInt(parts[0]) > Integer.parseInt(parts[1]);
    }
}
