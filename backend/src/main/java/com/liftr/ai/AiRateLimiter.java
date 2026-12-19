package com.liftr.ai;

import com.liftr.user.GuestGuard;

import com.liftr.common.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-user "sliding window" limit: at most N AI requests in any 60 minutes.
 * Kept in memory, which is fine for one server instance (a restart resets it).
 * With several instances you would move this to Redis or a library like Bucket4j.
 */
@Component
public class AiRateLimiter {

    private static final Duration WINDOW = Duration.ofHours(1);

    private final Map<Long, Deque<Instant>> calls = new ConcurrentHashMap<>();
    /** Guests try the AI a few times, so a demo can't use up the shared free Gemini quota. */
    static final int GUEST_REQUESTS_PER_HOUR = 5;

    private final AiProperties props;
    private final Clock clock;
    private final GuestGuard guestGuard;

    public AiRateLimiter(AiProperties props, Clock clock, GuestGuard guestGuard) {
        this.props = props;
        this.clock = clock;
        this.guestGuard = guestGuard;
    }

    public int limit(Long userId) {
        return guestGuard.isGuest(userId) ? Math.min(GUEST_REQUESTS_PER_HOUR, props.requestsPerHour()) : props.requestsPerHour();
    }

    /** Records one request, or throws 429 if the user is over the limit. */
    public void acquire(Long userId) {
        Instant now = clock.instant();
        int limit = limit(userId);
        Deque<Instant> times = calls.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (times) {
            dropOld(times, now);
            if (times.size() >= limit) {
                long minutes = Math.max(1, Duration.between(now, times.peekFirst().plus(WINDOW)).toMinutes() + 1);
                throw new TooManyRequestsException("You've used your " + limit
                        + " AI requests for this hour. Try again in about " + minutes + " min.");
            }
            times.addLast(now);
        }
    }

    public int remaining(Long userId) {
        int limit = limit(userId);
        Deque<Instant> times = calls.get(userId);
        if (times == null) {
            return limit;
        }
        synchronized (times) {
            dropOld(times, clock.instant());
            return Math.max(0, limit - times.size());
        }
    }

    private static void dropOld(Deque<Instant> times, Instant now) {
        while (!times.isEmpty() && !times.peekFirst().isAfter(now.minus(WINDOW))) {
            times.removeFirst();
        }
    }
}
