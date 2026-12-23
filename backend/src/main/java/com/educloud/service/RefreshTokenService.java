package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.config.EduCloudProperties;
import com.educloud.entity.RefreshToken;
import com.educloud.entity.User;
import com.educloud.exception.UnauthorizedException;
import com.educloud.repository.RefreshTokenRepository;
import com.educloud.util.TokenHashUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

/**
 * Manages persisted SHA-256-hashed refresh tokens with rotation and reuse detection.
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditLogService auditLogService;
    private final long refreshExpirationMs;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository,
                               AuditLogService auditLogService,
                               EduCloudProperties properties) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditLogService = auditLogService;
        this.refreshExpirationMs = properties.getJwt().getRefreshExpirationMs();
    }

    @Transactional
    public String issue(User user, String userAgent, String ipAddress) {
        String rawToken = TokenHashUtil.generateOpaqueToken();
        RefreshToken entity = new RefreshToken();
        entity.setUser(user);
        entity.setTokenHash(TokenHashUtil.sha256Hex(rawToken));
        entity.setExpiresAt(Instant.now().plusMillis(refreshExpirationMs));
        entity.setUserAgent(userAgent);
        entity.setIpAddress(ipAddress);
        refreshTokenRepository.save(entity);
        return rawToken;
    }

    /**
     * Validates an incoming refresh token, revokes it, and issues a replacement token.
     * If a previously revoked token is presented, all active tokens for that user are
     * immediately revoked (refresh-token reuse detection).
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RotationResult rotate(String rawToken, String userAgent, String ipAddress) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is missing.");
        }
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token."));

        User user = existing.getUser();
        if (existing.isRevoked()) {
            // Possible stolen token replay — revoke all active sessions for this user.
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
            auditLogService.record(user, "TOKEN_REUSE_DETECTED", "USER", String.valueOf(user.getId()),
                    Map.of("revokedAllSessions", true), ipAddress);
            throw new UnauthorizedException("Session revoked due to suspicious token reuse. Please log in again.");
        }

        if (existing.isExpired()) {
            existing.setRevokedAt(Instant.now());
            refreshTokenRepository.save(existing);
            throw new UnauthorizedException("Refresh token has expired. Please log in again.");
        }

        if (!user.isActive()) {
            refreshTokenRepository.revokeAllActiveByUserId(user.getId(), Instant.now());
            throw new UnauthorizedException("Account is deactivated.");
        }

        String newRawToken = TokenHashUtil.generateOpaqueToken();
        String newTokenHash = TokenHashUtil.sha256Hex(newRawToken);

        existing.setRevokedAt(Instant.now());
        existing.setReplacedByTokenHash(newTokenHash);
        refreshTokenRepository.save(existing);

        RefreshToken replacement = new RefreshToken();
        replacement.setUser(user);
        replacement.setTokenHash(newTokenHash);
        replacement.setExpiresAt(Instant.now().plusMillis(refreshExpirationMs));
        replacement.setUserAgent(userAgent);
        replacement.setIpAddress(ipAddress);
        refreshTokenRepository.save(replacement);

        return new RotationResult(user, newRawToken);
    }

    @Transactional
    public User revokeIfPresent(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return null;
        }
        String tokenHash = TokenHashUtil.sha256Hex(rawToken);
        return refreshTokenRepository.findByTokenHash(tokenHash)
                .map(rt -> {
                    if (!rt.isRevoked()) {
                        rt.setRevokedAt(Instant.now());
                        refreshTokenRepository.save(rt);
                    }
                    return rt.getUser();
                })
                .orElse(null);
    }

    @Transactional
    public int revokeAllForUser(Long userId) {
        return refreshTokenRepository.revokeAllActiveByUserId(userId, Instant.now());
    }

    public record RotationResult(User user, String newRawRefreshToken) {
    }
}
