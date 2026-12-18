package com.liftr.nutrition;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/** A catalogue food (seeded by Flyway). Only admins can add or change foods. */
@Entity
@Table(name = "foods")
@Getter
@lombok.Setter
@NoArgsConstructor
public class Food {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    @Column(name = "serving_desc", nullable = false, length = 60)
    private String servingDesc;

    @Column(nullable = false, precision = 6, scale = 1)
    private BigDecimal calories;

    @Column(name = "protein_g", nullable = false, precision = 6, scale = 1)
    private BigDecimal proteinG;

    @Column(name = "carbs_g", nullable = false, precision = 6, scale = 1)
    private BigDecimal carbsG;

    @Column(name = "fat_g", nullable = false, precision = 6, scale = 1)
    private BigDecimal fatG;
}
