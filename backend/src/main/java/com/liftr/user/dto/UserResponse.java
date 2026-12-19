package com.liftr.user.dto;

import com.liftr.user.User;

import java.time.Instant;

/** Safe view of a user: no password hash. */
public record UserResponse(Long id, String email, String fullName, String role, boolean profileCompleted, Instant createdAt,
                           Boolean monthlyExport, boolean emailUpdates, boolean guest, Instant guestExpiresAt) {

    public static UserResponse from(User user, boolean profileCompleted) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole().name(), profileCompleted,
                user.getCreatedAt(), user.getMonthlyExport(), user.isEmailUpdates(),
                user.isGuest(), user.getGuestExpiresAt());
    }
}
