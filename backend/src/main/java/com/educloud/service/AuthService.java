package com.educloud.service;

import com.educloud.audit.AuditLogService;
import com.educloud.dto.auth.AuthResponse;
import com.educloud.dto.auth.ChangePasswordRequest;
import com.educloud.dto.auth.LoginRequest;
import com.educloud.dto.auth.UserSummaryResponse;
import com.educloud.entity.Faculty;
import com.educloud.entity.Student;
import com.educloud.entity.User;
import com.educloud.exception.BadRequestException;
import com.educloud.exception.TooManyRequestsException;
import com.educloud.exception.UnauthorizedException;
import com.educloud.repository.FacultyRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.security.JwtTokenProvider;
import com.educloud.security.LoginRateLimiter;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final FacultyRepository facultyRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final LoginRateLimiter loginRateLimiter;
    private final AuditLogService auditLogService;

    public AuthService(UserRepository userRepository,
                       StudentRepository studentRepository,
                       FacultyRepository facultyRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       RefreshTokenService refreshTokenService,
                       LoginRateLimiter loginRateLimiter,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.facultyRepository = facultyRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.loginRateLimiter = loginRateLimiter;
        this.auditLogService = auditLogService;
    }

    @Transactional(noRollbackFor = {UnauthorizedException.class, TooManyRequestsException.class})
    public LoginResult login(LoginRequest request, String ipAddress, String userAgent) {
        String normalizedEmail = request.email().trim().toLowerCase();

        if (loginRateLimiter.isBlocked(ipAddress, normalizedEmail)) {
            auditLogService.record(null, "LOGIN_RATE_LIMITED", "AUTH", normalizedEmail,
                    Map.of("reason", "too_many_attempts"), ipAddress);
            throw new TooManyRequestsException("Too many failed login attempts. Please wait and try again.");
        }

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail).orElse(null);
        if (user == null || !user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            loginRateLimiter.recordFailure(ipAddress, normalizedEmail);
            auditLogService.record(user, "LOGIN_FAILED", "AUTH", normalizedEmail,
                    Map.of("reason", user == null ? "unknown_user" : (!user.isActive() ? "inactive" : "bad_password")),
                    ipAddress);
            throw new UnauthorizedException("Invalid email or password.");
        }

        loginRateLimiter.reset(ipAddress, normalizedEmail);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        EduCloudUserPrincipal principal = EduCloudUserPrincipal.fromUser(user);
        String accessToken = jwtTokenProvider.generateAccessToken(principal);
        String refreshToken = refreshTokenService.issue(user, userAgent, ipAddress);

        auditLogService.record(user, "LOGIN_SUCCESS", "USER", String.valueOf(user.getId()), null, ipAddress);

        AuthResponse authResponse = AuthResponse.bearer(
                accessToken, jwtTokenProvider.getAccessExpirationSeconds(), toUserSummary(user)
        );
        return new LoginResult(authResponse, refreshToken);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public LoginResult refresh(String rawRefreshToken, String ipAddress, String userAgent) {
        RefreshTokenService.RotationResult rotated = refreshTokenService.rotate(rawRefreshToken, userAgent, ipAddress);
        User user = rotated.user();

        EduCloudUserPrincipal principal = EduCloudUserPrincipal.fromUser(user);
        String newAccessToken = jwtTokenProvider.generateAccessToken(principal);

        auditLogService.record(user, "TOKEN_REFRESHED", "USER", String.valueOf(user.getId()), null, ipAddress);

        AuthResponse authResponse = AuthResponse.bearer(
                newAccessToken, jwtTokenProvider.getAccessExpirationSeconds(), toUserSummary(user)
        );
        return new LoginResult(authResponse, rotated.newRawRefreshToken());
    }

    @Transactional
    public void logout(String rawRefreshToken, String ipAddress) {
        User user = refreshTokenService.revokeIfPresent(rawRefreshToken);
        if (user != null) {
            auditLogService.record(user, "LOGOUT", "USER", String.valueOf(user.getId()), null, ipAddress);
        }
    }

    @Transactional(readOnly = true)
    public UserSummaryResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found."));
        return toUserSummary(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request, String ipAddress) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found."));

        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from your current password.");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        userRepository.save(user);

        // Invalidate all existing refresh tokens so compromised sessions are signed out.
        refreshTokenService.revokeAllForUser(user.getId());
        auditLogService.record(user, "PASSWORD_CHANGED", "USER", String.valueOf(user.getId()), null, ipAddress);
    }

    private UserSummaryResponse toUserSummary(User user) {
        Long studentId = studentRepository.findByUserId(user.getId()).map(Student::getId).orElse(null);
        Long facultyId = facultyRepository.findByUserId(user.getId()).map(Faculty::getId).orElse(null);
        return new UserSummaryResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRoles().stream().map(r -> r.getName().name()).sorted().toList(),
                user.isMustChangePassword(),
                studentId,
                facultyId
        );
    }

    public record LoginResult(AuthResponse response, String rawRefreshToken) {
    }
}
