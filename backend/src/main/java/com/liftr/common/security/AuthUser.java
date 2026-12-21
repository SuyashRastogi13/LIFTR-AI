package com.liftr.common.security;

/**
 * The logged-in user, as known from a valid JWT. Controllers receive it with
 * @AuthenticationPrincipal AuthUser user, and pass user.id() to services.
 * This is the ONLY source of "who is calling"; ids sent by the frontend are never trusted.
 *
 * @param role "USER" or "ADMIN", copied from the token. Admin endpoints check the
 *             database again, so taking admin away works at once, not at next login.
 * @param remember true when the user ticked "Remember me", so a refreshed token keeps the long lifetime.
 */
public record AuthUser(Long id, String email, String role, boolean remember) {

    public AuthUser(Long id, String email) {
        this(id, email, "USER");
    }

    public AuthUser(Long id, String email, String role) {
        this(id, email, role, false);
    }
}
