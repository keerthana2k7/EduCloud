package com.educloud.security;

import com.educloud.config.EduCloudProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

/**
 * Builds and reads the HttpOnly refresh token cookie scoped to {@code /api/v1/auth}.
 */
@Component
public class RefreshCookieHelper {

    private final EduCloudProperties.Cookie cookieProps;
    private final long refreshExpirationMs;

    public RefreshCookieHelper(EduCloudProperties properties) {
        this.cookieProps = properties.getCookie();
        this.refreshExpirationMs = properties.getJwt().getRefreshExpirationMs();
    }

    public ResponseCookie createRefreshCookie(String rawToken) {
        return ResponseCookie.from(cookieProps.getRefreshCookieName(), rawToken)
                .httpOnly(true)
                .secure(cookieProps.isSecure())
                .sameSite(cookieProps.getSameSite())
                .path(cookieProps.getRefreshCookiePath())
                .maxAge(Duration.ofMillis(refreshExpirationMs))
                .build();
    }

    public ResponseCookie clearRefreshCookie() {
        return ResponseCookie.from(cookieProps.getRefreshCookieName(), "")
                .httpOnly(true)
                .secure(cookieProps.isSecure())
                .sameSite(cookieProps.getSameSite())
                .path(cookieProps.getRefreshCookiePath())
                .maxAge(Duration.ZERO)
                .build();
    }

    public Optional<String> extractRefreshToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null || cookies.length == 0) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(c -> cookieProps.getRefreshCookieName().equals(c.getName()))
                .map(Cookie::getValue)
                .filter(v -> v != null && !v.isBlank())
                .findFirst();
    }
}
