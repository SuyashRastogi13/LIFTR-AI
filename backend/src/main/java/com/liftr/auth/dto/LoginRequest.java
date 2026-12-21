package com.liftr.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** @param rememberMe optional; true keeps this device signed in for 30 days instead of 1. */
public record LoginRequest(@NotBlank @Email @Size(max = 255) String email, @NotBlank @Size(max = 128) String password,
                           Boolean rememberMe) {

    public LoginRequest(String email, String password) {
        this(email, password, null);
    }

    public boolean remember() {
        return Boolean.TRUE.equals(rememberMe);
    }
}
