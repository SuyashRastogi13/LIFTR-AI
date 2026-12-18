package com.liftr.common.security;

import com.liftr.common.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;

/**
 * Creates and checks JSON Web Tokens.
 * A JWT is three Base64 parts: header.payload.signature. The signature is an
 * HMAC-SHA256 of the first two parts using our secret, so anyone can read the
 * payload but nobody can change it (or forge one) without the secret.
 */
@Service
public class JwtService {

    private final SecretKey key;
    private final Duration lifetime;
    private final Clock clock;

    public JwtService(AppProperties props, Clock clock) {
        this.key = Keys.hmacShaKeyFor(props.jwt().secret().getBytes(StandardCharsets.UTF_8));
        this.lifetime = Duration.ofMinutes(props.jwt().expirationMinutes());
        this.clock = clock;
    }

    public String createToken(Long userId, String email) {
        return createToken(userId, email, "USER");
    }

    public String createToken(Long userId, String email, String role) {
        Instant now = clock.instant();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("email", email)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(lifetime)))
                .signWith(key)
                .compact();
    }

    public long lifetimeSeconds() {
        return lifetime.toSeconds();
    }

    /** Returns the user if the token is valid and not expired; empty otherwise. */
    public Optional<AuthUser> parse(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String role = claims.get("role", String.class);
            return Optional.of(new AuthUser(Long.valueOf(claims.getSubject()), claims.get("email", String.class),
                    "ADMIN".equals(role) ? "ADMIN" : "USER"));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
