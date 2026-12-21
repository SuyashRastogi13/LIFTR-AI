package com.liftr.common.security;

import com.liftr.common.config.AppProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Creates and checks JSON Web Tokens.
 * A JWT is three Base64 parts: header.payload.signature. The signature is an
 * HMAC-SHA256 of the first two parts using our secret, so anyone can read the
 * payload but nobody can change it (or forge one) without the secret.
 */
@Service
public class JwtService {

    private static final String STAMP_CLAIM = "pws";
    private static final String REMEMBER_CLAIM = "rem";
    private static final Duration DEFAULT_REMEMBER = Duration.ofDays(30);

    private final SecretKey key;
    private final Duration lifetime;
    private final Duration rememberLifetime;
    private final Clock clock;

    public JwtService(AppProperties props, Clock clock) {
        this.key = Keys.hmacShaKeyFor(props.jwt().secret().getBytes(StandardCharsets.UTF_8));
        this.lifetime = Duration.ofMinutes(props.jwt().expirationMinutes());
        long remember = props.jwt().rememberMinutes();
        this.rememberLifetime = remember > 0 ? Duration.ofMinutes(remember) : DEFAULT_REMEMBER;
        this.clock = clock;
    }

    public String createToken(Long userId, String email) {
        return createToken(userId, email, "USER");
    }

    public String createToken(Long userId, String email, String role) {
        return createToken(userId, email, role, null);
    }

    /**
     * @param passwordStamp short fingerprint of the user's current password hash (see {@link #passwordStamp}).
     *                      When the password changes, the stamp changes, so every older token stops working.
     */
    public String createToken(Long userId, String email, String role, String passwordStamp) {
        return createToken(userId, email, role, passwordStamp, false);
    }

    /**
     * @param remember "Remember me": the token lasts {@code rememberLifetime} (30 days by default)
     *                 instead of the normal lifetime (1 day). A password change still ends it at once.
     */
    public String createToken(Long userId, String email, String role, String passwordStamp, boolean remember) {
        Instant now = clock.instant();
        var builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("email", email)
                .claim("role", role);
        if (passwordStamp != null) {
            builder.claim(STAMP_CLAIM, passwordStamp);
        }
        if (remember) {
            builder.claim(REMEMBER_CLAIM, true);
        }
        return builder
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(remember ? rememberLifetime : lifetime)))
                .signWith(key)
                .compact();
    }

    public long lifetimeSeconds() {
        return lifetime.toSeconds();
    }

    public long lifetimeSeconds(boolean remember) {
        return (remember ? rememberLifetime : lifetime).toSeconds();
    }

    /** What a valid token says: who it is for, and the password stamp it was issued with (may be null). */
    public record TokenData(AuthUser user, String passwordStamp) {
    }

    /**
     * A short, one-way fingerprint of a password hash. It goes into each token so that
     * changing or resetting the password logs out every other device. It is a hash of a
     * hash, so it reveals nothing useful about the password.
     */
    public static String passwordStamp(String passwordHash) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(passwordHash.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Returns the user if the token is valid and not expired; empty otherwise. */
    public Optional<AuthUser> parse(String token) {
        return parseToken(token).map(TokenData::user);
    }

    /** Like {@link #parse}, but also returns the password stamp inside the token. */
    public Optional<TokenData> parseToken(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            String role = claims.get("role", String.class);
            AuthUser user = new AuthUser(Long.valueOf(claims.getSubject()), claims.get("email", String.class),
                    "ADMIN".equals(role) ? "ADMIN" : "USER", Boolean.TRUE.equals(claims.get(REMEMBER_CLAIM, Boolean.class)));
            return Optional.of(new TokenData(user, claims.get(STAMP_CLAIM, String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
