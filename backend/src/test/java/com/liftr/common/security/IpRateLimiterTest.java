package com.liftr.common.security;

import com.liftr.common.exception.TooManyRequestsException;
import com.liftr.common.security.IpRateLimiter.Action;
import com.liftr.common.web.ClientIp;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IpRateLimiterTest {

    /** A clock the test can move forward. */
    static class TestClock extends Clock {
        Instant now = Instant.parse("2026-12-19T10:00:00Z");

        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    void blocksAnIpOverTheLimitUntilTheWindowPasses() {
        TestClock clock = new TestClock();
        IpRateLimiter limiter = new IpRateLimiter(clock, 3, 60, 10, 600, 10);
        for (int i = 0; i < 3; i++) {
            limiter.acquire(Action.REGISTER, "1.2.3.4");
        }
        assertThatThrownBy(() -> limiter.acquire(Action.REGISTER, "1.2.3.4"))
                .isInstanceOf(TooManyRequestsException.class);
        // Other IPs and other actions are counted separately.
        limiter.acquire(Action.REGISTER, "5.6.7.8");
        limiter.acquire(Action.LOGIN, "1.2.3.4");

        clock.now = clock.now.plus(Duration.ofMinutes(61));
        limiter.acquire(Action.REGISTER, "1.2.3.4");
    }

    @Test
    void clientIpUsesTheFirstForwardedAddress() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("10.0.0.5");
        assertThat(ClientIp.of(req)).isEqualTo("10.0.0.5");
        req.addHeader("X-Forwarded-For", "203.0.113.9, 10.1.2.3");
        assertThat(ClientIp.of(req)).isEqualTo("203.0.113.9");
    }
}
