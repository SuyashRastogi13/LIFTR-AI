package com.liftr.ai;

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
    private final AiProperties props;
    private final Clock clock;

    public AiRateLimiter(AiProperties props, Clock clock) {
        this.props = props;
        this.clock = clock;
    }

    /** Records one request, or throws 429 if the user is over the limit. */
    public void acquire(Long userId) {
        Instant now = clock.instant();
        Deque<Instant> times = calls.computeIfAbsent(userId, id -> new ArrayDeque<>());
        synchronized (times) {
            dropOld(times, now);
            if (times.size() >= props.requestsPerHour()) {
                long minutes = Math.max(1, Duration.between(now, times.peekFirst().plus(WINDOW)).toMinutes() + 1);
                throw new TooManyRequestsException("You've used your " + props.requestsPerHour()
                        + " AI requests for this hour. Try again in about " + minutes + " min.");
            }
            times.addLast(now);
        }
    }

    public int remaining(Long userId) {
        Deque<Instant> times = calls.get(userId);
        if (times == null) {
            return props.requestsPerHour();
        }
        synchronized (times) {
            dropOld(times, clock.instant());
            return Math.max(0, props.requestsPerHour() - times.size());
        }
    }

    private static void dropOld(Deque<Instant> times, Instant now) {
        while (!times.isEmpty() && !times.peekFirst().isAfter(now.minus(WINDOW))) {
            times.removeFirst();
        }
    }
}
