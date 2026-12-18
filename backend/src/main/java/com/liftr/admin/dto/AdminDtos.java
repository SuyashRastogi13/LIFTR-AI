package com.liftr.admin.dto;

import com.liftr.user.Role;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;

/** Request and response shapes for the admin pages, kept together because they are small. */
public final class AdminDtos {

    private AdminDtos() {
    }

    /** App-wide counts. No personal data beyond what an admin needs to run the app. */
    public record StatsResponse(long users, long admins, long newUsersLast7Days, long foodEntries, long workouts,
                                long waterEntries, long foods) {
    }

    public record AdminUserResponse(Long id, String fullName, String email, Role role, boolean profileCompleted,
                                    Instant createdAt) {
    }

    public record RoleRequest(@NotNull Role role) {
    }

    /** A catalogue food. Values are per serving. */
    public record FoodRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 60) String servingDesc,
            @NotNull @DecimalMin("0") @DecimalMax("3000") BigDecimal calories,
            @NotNull @DecimalMin("0") @DecimalMax("300") BigDecimal proteinG,
            @NotNull @DecimalMin("0") @DecimalMax("500") BigDecimal carbsG,
            @NotNull @DecimalMin("0") @DecimalMax("300") BigDecimal fatG) {
    }
}
