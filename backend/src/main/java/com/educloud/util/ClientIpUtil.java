package com.educloud.util;

import jakarta.servlet.http.HttpServletRequest;

import java.util.regex.Pattern;

/**
 * Extracts client IP address safely.
 *
 * <p>By default, {@code X-Forwarded-For} is <strong>ignored</strong> to prevent
 * IP-spoofing bypasses of rate limiting and audit-log poisoning. Enable
 * {@code educloud.security.trust-proxy-headers=true} only when deployed behind
 * a trusted reverse proxy (e.g., Nginx) that strips/overwrites client headers.
 */
public final class ClientIpUtil {

    private static final Pattern SAFE_IP_PATTERN = Pattern.compile("^[0-9a-fA-F:.]{2,45}$");
    private static volatile boolean trustProxyHeaders = false;

    private ClientIpUtil() {
    }

    public static void configureTrustProxyHeaders(boolean trust) {
        trustProxyHeaders = trust;
    }

    public static String extractIp(HttpServletRequest request) {
        return extractIp(request, trustProxyHeaders);
    }

    public static String extractIp(HttpServletRequest request, boolean trustForwardedHeaders) {
        if (request == null) {
            return null;
        }
        if (trustForwardedHeaders) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                String candidate = forwarded.split(",")[0].trim();
                if (SAFE_IP_PATTERN.matcher(candidate).matches()) {
                    return candidate;
                }
            }
        }
        String remote = request.getRemoteAddr();
        if (remote == null) {
            return null;
        }
        return remote.length() > 45 ? remote.substring(0, 45) : remote;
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
