package com.liftr.workout;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Library exercise (seeded by Flyway). */
@Entity
@Table(name = "exercises")
@Getter
@NoArgsConstructor
public class Exercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "muscle_group", nullable = false, length = 20)
    private MuscleGroup muscleGroup;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Equipment equipment;

    @Column(length = 500)
    private String description;
}
