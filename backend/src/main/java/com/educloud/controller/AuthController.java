package com.educloud.controller;

import com.educloud.dto.auth.AuthResponse;
import com.educloud.dto.auth.ChangePasswordRequest;
import com.educloud.dto.auth.LoginRequest;
import com.educloud.dto.auth.UserSummaryResponse;
import com.educloud.security.EduCloudUserPrincipal;
import com.educloud.security.RefreshCookieHelper;
import com.educloud.service.AuthService;
import com.educloud.util.ClientIpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login, rotating refresh tokens, logout, CSRF token, and password management")
public class AuthController {

    private final AuthService authService;
    private final RefreshCookieHelper refreshCookieHelper;

    public AuthController(AuthService authService, RefreshCookieHelper refreshCookieHelper) {
        this.authService = authService;
        this.refreshCookieHelper = refreshCookieHelper;
    }

    @GetMapping("/csrf")
    @Operation(summary = "Issue CSRF cookie token for cookie-authenticated endpoints (/refresh, /logout)")
    public ResponseEntity<Map<String, String>> csrf(CsrfToken csrfToken) {
        return ResponseEntity.ok(Map.of(
                "headerName", csrfToken.getHeaderName(),
                "token", csrfToken.getToken()
        ));
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password; returns JWT access token and sets HttpOnly refresh cookie")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request,
                                              HttpServletRequest httpRequest,
                                              CsrfToken csrfToken) {
        // Eagerly materialize CSRF token cookie so SPA clients can call /refresh & /logout immediately.
        if (csrfToken != null) {
            csrfToken.getToken();
        }
        AuthService.LoginResult result = authService.login(
                request,
                ClientIpUtil.extractIp(httpRequest),
                ClientIpUtil.extractUserAgent(httpRequest)
        );
        ResponseCookie cookie = refreshCookieHelper.createRefreshCookie(result.rawRefreshToken());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(result.response());
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate HttpOnly refresh token cookie and issue a fresh JWT access token (requires X-XSRF-TOKEN header)")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest httpRequest) {
        String rawRefreshToken = refreshCookieHelper.extractRefreshToken(httpRequest).orElse(null);
        AuthService.LoginResult result = authService.refresh(
                rawRefreshToken,
                ClientIpUtil.extractIp(httpRequest),
                ClientIpUtil.extractUserAgent(httpRequest)
        );
        ResponseCookie newCookie = refreshCookieHelper.createRefreshCookie(result.rawRefreshToken());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, newCookie.toString())
                .body(result.response());
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke current refresh token and clear refresh cookie (requires X-XSRF-TOKEN header)")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        String rawRefreshToken = refreshCookieHelper.extractRefreshToken(httpRequest).orElse(null);
        authService.logout(rawRefreshToken, ClientIpUtil.extractIp(httpRequest));
        ResponseCookie cleared = refreshCookieHelper.clearRefreshCookie();
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cleared.toString())
                .build();
    }

    @GetMapping("/me")
    @Operation(summary = "Return the currently authenticated user's profile summary and roles")
    public ResponseEntity<UserSummaryResponse> me(@AuthenticationPrincipal EduCloudUserPrincipal principal) {
        return ResponseEntity.ok(authService.getCurrentUser(principal.getId()));
    }

    @PostMapping("/change-password")
    @Operation(summary = "Change password for the currently authenticated user and revoke existing refresh sessions")
    public ResponseEntity<Map<String, String>> changePassword(
            @AuthenticationPrincipal EduCloudUserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request,
            HttpServletRequest httpRequest) {
        authService.changePassword(principal.getId(), request, ClientIpUtil.extractIp(httpRequest));
        ResponseCookie cleared = refreshCookieHelper.clearRefreshCookie();
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cleared.toString())
                .body(Map.of("message", "Password updated successfully. Please log in again."));
    }
}
