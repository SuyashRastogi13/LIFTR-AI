package com.liftr.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Fitness profile and daily targets. One-to-one with User: the unique
 * user_id column guarantees a user has at most one profile.
 */
@Entity
@Table(name = "user_profiles")
@Getter
@Setter
@NoArgsConstructor
public class UserProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LAZY: the User row is only loaded if code actually calls getUser().
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false)
    private Integer age;

    @Column(name = "height_cm", nullable = false, precision = 5, scale = 1)
    private BigDecimal heightCm;

    @Column(name = "weight_kg", nullable = false, precision = 5, scale = 1)
    private BigDecimal weightKg;

    // EnumType.STRING stores "MALE" rather than 0, so reordering the enum can't corrupt data.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Sex sex;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Goal goal;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_level", nullable = false, length = 30)
    private ActivityLevel activityLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Experience experience;

    @Column(name = "workout_days", nullable = false)
    private Integer workoutDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "dietary_preference", length = 30)
    private DietaryPreference dietaryPreference;

    @Column(name = "dietary_restrictions", length = 500)
    private String dietaryRestrictions;

    @Column(name = "calorie_target")
    private Integer calorieTarget;

    @Column(name = "protein_target_g")
    private Integer proteinTargetG;

    @Column(name = "carbs_target_g")
    private Integer carbsTargetG;

    @Column(name = "fat_target_g")
    private Integer fatTargetG;

    @Column(name = "water_goal_ml", nullable = false)
    private Integer waterGoalMl = 2500;

    /** Only used to suggest a water goal; it never changes the goal by itself. */
    @Column(name = "takes_creatine", nullable = false)
    private boolean takesCreatine;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
