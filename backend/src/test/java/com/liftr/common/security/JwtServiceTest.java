package com.liftr.common.security;

import com.liftr.common.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final AppProperties PROPS = new AppProperties(
            new AppProperties.Jwt("test-secret-that-is-at-least-32-characters-long", 60, 0), null, null);
    private static final Instant NOW = Instant.parse("2026-12-18T10:00:00Z");

    private JwtService serviceAt(Instant instant) {
        return new JwtService(PROPS, Clock.fixed(instant, ZoneOffset.UTC));
    }

    @Test
    void createdTokenParsesBackToTheSameUser() {
        JwtService jwt = serviceAt(NOW);
        String token = jwt.createToken(42L, "a@b.com");
        assertThat(jwt.parse(token)).contains(new AuthUser(42L, "a@b.com"));
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = serviceAt(NOW);
        String token = jwt.createToken(42L, "a@b.com");
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");
        assertThat(jwt.parse(tampered)).isEmpty();
    }

    @Test
    void expiredTokenIsRejected() {
        String token = serviceAt(NOW).createToken(42L, "a@b.com");
        assertThat(serviceAt(NOW.plus(Duration.ofMinutes(61))).parse(token)).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService other = new JwtService(new AppProperties(
                new AppProperties.Jwt("a-completely-different-secret-of-32-chars!!", 60, 0), null, null),
                Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(serviceAt(NOW).parse(other.createToken(1L, "x@y.com"))).isEmpty();
    }

    @Test
    void rememberMeTokenLasts30Days() {
        String token = serviceAt(NOW).createToken(42L, "a@b.com", "USER", "stamp", true);
        assertThat(serviceAt(NOW.plus(Duration.ofDays(29))).parse(token))
                .contains(new AuthUser(42L, "a@b.com", "USER", true));
        assertThat(serviceAt(NOW.plus(Duration.ofDays(30)).plusSeconds(1)).parse(token)).isEmpty();
        assertThat(serviceAt(NOW).lifetimeSeconds(true)).isEqualTo(30L * 24 * 3600);
    }

    @Test
    void garbageIsRejected() {
        assertThat(serviceAt(NOW).parse("not-a-jwt")).isEmpty();
    }
}
