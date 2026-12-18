package com.liftr.common.security;

/**
 * The logged-in user, as known from a valid JWT. Controllers receive it with
 * @AuthenticationPrincipal AuthUser user, and pass user.id() to services.
 * This is the ONLY source of "who is calling"; ids sent by the frontend are never trusted.
 */
public record AuthUser(Long id, String email) {
}
