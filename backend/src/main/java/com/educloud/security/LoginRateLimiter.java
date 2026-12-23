package com.educloud.security;

import com.educloud.config.EduCloudProperties;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory sliding-window login rate limiter keyed by client IP and email.
 * Protects against brute-force password guessing attacks.
 *
 * <p>Note: For multi-instance horizontal scaling in production, swap the backing
 * map for Redis or AWS API Gateway throttling rules.
 */
@Component
public class LoginRateLimiter {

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
            return timestamps.size() >= maxAttempts;
        }
    }

    public void recordFailure(String ipAddress, String email) {
        String key = buildKey(ipAddress, email);
        Deque<Instant> timestamps = attempts.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant now = Instant.now();
        synchronized (timestamps) {
            pruneOld(timestamps, now);
            timestamps.addLast(now);
        }
    }

    public void reset(String ipAddress, String email) {
        attempts.remove(buildKey(ipAddress, email));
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
