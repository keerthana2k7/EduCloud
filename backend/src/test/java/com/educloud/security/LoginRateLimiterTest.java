package com.educloud.security;

import com.educloud.config.EduCloudProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimiterTest {

    @Test
    @DisplayName("Blocks after max failed attempts and resets after successful login")
    void shouldBlockAndReset() {
        EduCloudProperties props = new EduCloudProperties();
        props.getRateLimit().setLoginMaxAttempts(3);
        props.getRateLimit().setLoginWindowSeconds(60);

        LoginRateLimiter limiter = new LoginRateLimiter(props);

        limiter.recordFailure("127.0.0.1", "user@educloud.dev");
        limiter.recordFailure("127.0.0.1", "user@educloud.dev");
        assertThat(limiter.isBlocked("127.0.0.1", "user@educloud.dev")).isFalse();

        limiter.recordFailure("127.0.0.1", "user@educloud.dev");
        assertThat(limiter.isBlocked("127.0.0.1", "USER@educloud.dev")).isTrue();
        // Different IP or email is unaffected
        assertThat(limiter.isBlocked("10.0.0.2", "user@educloud.dev")).isFalse();

        limiter.reset("127.0.0.1", "user@educloud.dev");
        assertThat(limiter.isBlocked("127.0.0.1", "user@educloud.dev")).isFalse();
    }
}
