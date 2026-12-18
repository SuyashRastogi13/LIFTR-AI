package com.liftr.user.dto;

import com.liftr.user.User;

import java.time.Instant;

/** Safe view of a user: no password hash. */
public record UserResponse(Long id, String email, String fullName, boolean profileCompleted, Instant createdAt) {

    public static UserResponse from(User user, boolean profileCompleted) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), profileCompleted, user.getCreatedAt());
    }
}
