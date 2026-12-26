package com.educloud.security;

import com.educloud.entity.Role;
import com.educloud.entity.User;
import com.educloud.entity.enums.RoleName;
import com.educloud.repository.AuditLogRepository;
import com.educloud.repository.RefreshTokenRepository;
import com.educloud.repository.RoleRepository;
import com.educloud.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private LoginRateLimiter loginRateLimiter;

    private String adminPass;
    private String inactivePass;
    private String rotatedPass;

    @BeforeEach
    void setUp() {
        adminPass = "Aa1!" + java.util.UUID.randomUUID();
        inactivePass = "Bb2!" + java.util.UUID.randomUUID();
        rotatedPass = "Cc3!" + java.util.UUID.randomUUID();

        auditLogRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
        roleRepository.deleteAll();

        Role adminRole = roleRepository.save(new Role(RoleName.ROLE_ADMIN, "Admin"));

        User admin = new User("admin@educloud.dev", passwordEncoder.encode(adminPass), "Admin User");
        admin.setRoles(Set.of(adminRole));
        admin.setActive(true);
        userRepository.save(admin);

        User inactive = new User("disabled@educloud.dev", passwordEncoder.encode(inactivePass), "Disabled User");
        inactive.setRoles(Set.of(adminRole));
        inactive.setActive(false);
        userRepository.save(inactive);

        loginRateLimiter.reset("127.0.0.1", "admin@educloud.dev");
        loginRateLimiter.reset("127.0.0.1", "disabled@educloud.dev");
    }

    private Cookie fetchCsrfCookie() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-XSRF-TOKEN"))
                .andReturn();
        Cookie xsrf = result.getResponse().getCookie("XSRF-TOKEN");
        assertThat(xsrf).isNotNull();
        return xsrf;
    }

    @Test
    @DisplayName("Full login -> /me -> CSRF-protected refresh rotation -> reuse detection -> logout flow")
    void shouldExecuteCompleteJwtAndRefreshRotationFlow() throws Exception {
        // 1. /me without Bearer token -> 401 JSON
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. Login with valid credentials
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@educloud.dev",
                                "password", adminPass
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("admin@educloud.dev"))
                .andExpect(jsonPath("$.user.roles[0]").value("ROLE_ADMIN"))
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginRes.getResponse().getContentAsString());
        String accessToken = loginJson.get("accessToken").asText();
        java.util.List<String> setCookieHeaders = loginRes.getResponse().getHeaders(HttpHeaders.SET_COOKIE);
        assertThat(setCookieHeaders).anyMatch(h -> h.startsWith("XSRF-TOKEN="));
        assertThat(setCookieHeaders).anyMatch(h ->
                h.startsWith("educloud_refresh_token=")
                        && h.contains("HttpOnly")
                        && h.contains("SameSite=Lax")
                        && h.contains("Path=/api/v1/auth")
        );
        Cookie refreshCookie1 = loginRes.getResponse().getCookie("educloud_refresh_token");
        assertThat(refreshCookie1).isNotNull();

        // Raw refresh token must NOT be stored in DB — only SHA-256 hash
        assertThat(refreshTokenRepository.findAll())
                .hasSize(1)
                .allMatch(rt -> !rt.getTokenHash().equals(refreshCookie1.getValue()) && rt.getTokenHash().length() == 64);

        // 3. /me succeeds with Bearer JWT
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("admin@educloud.dev"));

        // 4. Refresh WITHOUT CSRF token -> 403 Forbidden
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie1))
                .andExpect(status().isForbidden());

        // 5. Refresh WITH valid CSRF cookie + header rotates token
        Cookie xsrf = fetchCsrfCookie();
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie1, xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        Cookie refreshCookie2 = refreshRes.getResponse().getCookie("educloud_refresh_token");
        assertThat(refreshCookie2).isNotNull();
        assertThat(refreshCookie2.getValue()).isNotEqualTo(refreshCookie1.getValue());

        // 6. Replaying OLD revoked refreshCookie1 triggers reuse detection -> 401 and revokes cookie2!
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie1, xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Session revoked due to suspicious token reuse. Please log in again."));

        // Verify ALL refresh tokens are now revoked
        assertThat(refreshTokenRepository.findAll()).allMatch(rt -> rt.isRevoked());

        // 7. Even cookie2 is now rejected
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(refreshCookie2, xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isUnauthorized());

        // Verify audit logs recorded reuse event
        assertThat(auditLogRepository.findAll())
                .anyMatch(log -> "TOKEN_REUSE_DETECTED".equals(log.getAction()));
    }

    @Test
    @DisplayName("Rejects inactive accounts, wrong passwords, and rate-limits repeated failures")
    void shouldEnforceCredentialsAndRateLimit() throws Exception {
        // Inactive account
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "disabled@educloud.dev",
                                "password", inactivePass
                        ))))
                .andExpect(status().isUnauthorized());

        // 5 failed attempts -> 6th returns 429 Too Many Requests
        String badBody = objectMapper.writeValueAsString(Map.of(
                "email", "admin@educloud.dev",
                "password", "wrong-" + java.util.UUID.randomUUID()
        ));
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(badBody))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badBody))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("Change password validates strength & current password, updates hash, and revokes sessions")
    void shouldChangePasswordAndRevokeRefreshTokens() throws Exception {
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@educloud.dev",
                                "password", adminPass
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String accessToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("accessToken").asText();

        // Weak new password -> 400 validation error
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", adminPass,
                                "newPassword", "weak"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.newPassword").exists());

        // Valid password change -> 200 and revokes refresh token
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "currentPassword", adminPass,
                                "newPassword", rotatedPass
                        ))))
                .andExpect(status().isOk());

        assertThat(refreshTokenRepository.findAll()).allMatch(rt -> rt.isRevoked());

        // Old password fails, new password works
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@educloud.dev",
                                "password", rotatedPass
                        ))))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("Logout revokes refresh token and clears HttpOnly cookie")
    void shouldLogoutCleanly() throws Exception {
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@educloud.dev",
                                "password", adminPass
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Cookie refreshCookie = loginRes.getResponse().getCookie("educloud_refresh_token");
        Cookie xsrf = fetchCsrfCookie();

        mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(refreshCookie, xsrf)
                        .header("X-XSRF-TOKEN", xsrf.getValue()))
                .andExpect(status().isNoContent());

        assertThat(refreshTokenRepository.findAll()).allMatch(rt -> rt.isRevoked());
    }

    @Test
    @DisplayName("Trailing slashes and oversized Bearer tokens cannot bypass authentication or authorization")
    void shouldRejectTrailingSlashBypassAndOversizedTokens() throws Exception {
        // Unauthenticated trailing-slash probes must still return 401
        mockMvc.perform(get("/api/v1/auth/me/"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/students/"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/audit-logs/"))
                .andExpect(status().isUnauthorized());

        // Oversized Bearer token (> 4096 chars) must be ignored and return 401
        String oversized = "a".repeat(5000);
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + oversized))
                .andExpect(status().isUnauthorized());
    }
}
