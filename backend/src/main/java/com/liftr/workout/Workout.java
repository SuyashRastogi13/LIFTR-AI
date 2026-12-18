package com.liftr.workout;

import com.liftr.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * A completed workout session and its exercises.
 * cascade = ALL + orphanRemoval: saving/deleting the workout saves/deletes its
 * exercises too, and removing one from the list deletes its row.
 */
@Entity
@Table(name = "workouts")
@Getter
@Setter
@NoArgsConstructor
public class Workout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Set when the workout was logged from a plan day. */
    @Column(name = "plan_id")
    private Long planId;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "workout_date", nullable = false)
    private LocalDate workoutDate;

    @Column(name = "duration_min")
    private Integer durationMin;

    @Column(length = 1000)
    private String notes;

    @OneToMany(mappedBy = "workout", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<WorkoutExercise> exercises = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Keeps both sides of the relationship in sync. */
    public void replaceExercises(List<WorkoutExercise> items) {
        exercises.clear();
        for (int i = 0; i < items.size(); i++) {
            WorkoutExercise we = items.get(i);
            we.setWorkout(this);
            we.setPosition(i);
            exercises.add(we);
        }
    }
}
