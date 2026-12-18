package com.liftr.auth.dto;

import com.liftr.user.dto.UserResponse;

/** What the frontend gets after register/login: the token to store, and who logged in. */
public record AuthResponse(String token, long expiresInSeconds, UserResponse user) {
}
