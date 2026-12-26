package com.educloud.security;

import com.educloud.config.EduCloudProperties;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window login rate limiter keyed by client IP and email.
 * Includes bounded capacity and expired-entry eviction to prevent memory exhaustion
 * under high-cardinality brute-force sprays.
 *
 * <p>Note: For multi-instance horizontal scaling in production, swap the backing
 * store for Redis or AWS API Gateway throttling rules.
 */
@Component
public class LoginRateLimiter {

    static final int MAX_TRACKED_KEYS = 10_000;

    private final int maxAttempts;
    private final long windowSeconds;
    private final ConcurrentHashMap<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

    public LoginRateLimiter(EduCloudProperties properties) {
        this.maxAttempts = Math.max(1, properties.getRateLimit().getLoginMaxAttempts());
        this.windowSeconds = Math.max(1L, properties.getRateLimit().getLoginWindowSeconds());
    }

    public boolean isBlocked(String ipAddress, String email) {
        String key = buildKey(ipAddress, email);
        Deque<Instant> timestamps = attempts.get(key);
        if (timestamps == null) {
            return false;
        }
        synchronized (timestamps) {
            pruneOld(timestamps, Instant.now());
            if (timestamps.isEmpty()) {
                attempts.remove(key, timestamps);
                return false;
            }
            return timestamps.size() >= maxAttempts;
        }
    }

    public void recordFailure(String ipAddress, String email) {
        Instant now = Instant.now();
        if (attempts.size() >= MAX_TRACKED_KEYS) {
            evictExpired(now);
            // If map is still saturated with active keys, drop oldest-seen key to bound heap usage.
            if (attempts.size() >= MAX_TRACKED_KEYS) {
                attempts.keySet().stream().findFirst().ifPresent(attempts::remove);
            }
        }
        String key = buildKey(ipAddress, email);
        Deque<Instant> timestamps = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            pruneOld(timestamps, now);
            timestamps.addLast(now);
        }
    }

    public void reset(String ipAddress, String email) {
        attempts.remove(buildKey(ipAddress, email));
    }

    int trackedKeyCount() {
        return attempts.size();
    }

    private void evictExpired(Instant now) {
        for (Map.Entry<String, Deque<Instant>> entry : attempts.entrySet()) {
            Deque<Instant> deque = entry.getValue();
            synchronized (deque) {
                pruneOld(deque, now);
                if (deque.isEmpty()) {
                    attempts.remove(entry.getKey(), deque);
                }
            }
        }
    }

    private void pruneOld(Deque<Instant> timestamps, Instant now) {
        Instant cutoff = now.minusSeconds(windowSeconds);
        while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
            timestamps.pollFirst();
        }
    }

    private String buildKey(String ipAddress, String email) {
        String safeIp = (ipAddress == null || ipAddress.isBlank()) ? "unknown" : ipAddress.trim();
        String safeEmail = (email == null) ? "" : email.trim().toLowerCase(Locale.ROOT);
        return safeIp + "|" + safeEmail;
    }
}
