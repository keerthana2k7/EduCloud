package com.educloud.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Extracts client IP address safely (prefers the first address in X-Forwarded-For
 * when running behind Nginx reverse proxy).
 */
public final class ClientIpUtil {

    private ClientIpUtil() {
    }

    public static String extractIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String first = forwarded.split(",")[0].trim();
            return first.length() > 45 ? first.substring(0, 45) : first;
        }
        String remote = request.getRemoteAddr();
        return (remote != null && remote.length() > 45) ? remote.substring(0, 45) : remote;
    }

    public static String extractUserAgent(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String ua = request.getHeader("User-Agent");
        if (ua == null) {
            return null;
        }
        return ua.length() > 255 ? ua.substring(0, 255) : ua;
    }
}
