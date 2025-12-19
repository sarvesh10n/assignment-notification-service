package tech.notification.service.queue;

import java.time.Duration;

public final class RetryPolicy {
    private RetryPolicy() {}

    public static Duration backoff(int nextAttemptNumber, int baseSeconds) {
        // nextAttemptNumber is 1..N
        long seconds = (long) baseSeconds * (1L << Math.max(0, nextAttemptNumber - 1));
        return Duration.ofSeconds(seconds);
    }
}