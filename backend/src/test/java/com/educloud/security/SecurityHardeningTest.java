package com.educloud.security;

import com.educloud.audit.AuditLogService;
import com.educloud.config.DevAccountPasswordInitializer;
import com.educloud.config.EduCloudProperties;
import com.educloud.entity.Role;
import com.educloud.entity.User;
import com.educloud.entity.enums.DocumentType;
import com.educloud.entity.enums.RoleName;
import com.educloud.exception.BadRequestException;
import com.educloud.repository.DocumentRepository;
import com.educloud.repository.StudentRepository;
import com.educloud.repository.UserRepository;
import com.educloud.service.DocumentService;
import com.educloud.storage.StorageService;
import com.educloud.util.ClientIpUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SecurityHardeningTest {

    @Test
    @DisplayName("ClientIpUtil ignores forged X-Forwarded-For by default and rejects injection when trusted")
    void shouldPreventForwardedForSpoofing() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("198.51.100.10");
        req.addHeader("X-Forwarded-For", "203.0.113.99");

        // Safe default: ignore untrusted proxy header
        assertThat(ClientIpUtil.extractIp(req, false)).isEqualTo("198.51.100.10");

        // Trusted proxy: accept valid IPv4 header
        assertThat(ClientIpUtil.extractIp(req, true)).isEqualTo("203.0.113.99");

        // Trusted proxy: reject invalid/injected value and fall back to remoteAddr
        MockHttpServletRequest injected = new MockHttpServletRequest();
        injected.setRemoteAddr("198.51.100.10");
        injected.addHeader("X-Forwarded-For", "127.0.0.1\r\nFakeLog: evil");
        assertThat(ClientIpUtil.extractIp(injected, true)).isEqualTo("198.51.100.10");
    }

    @Test
    @DisplayName("LoginRateLimiter enforces bounded key capacity under high-cardinality sprays")
    void shouldBoundTrackedKeyCount() {
        EduCloudProperties props = new EduCloudProperties();
        props.getRateLimit().setLoginMaxAttempts(5);
        props.getRateLimit().setLoginWindowSeconds(60);
        LoginRateLimiter limiter = new LoginRateLimiter(props);

        for (int i = 0; i < LoginRateLimiter.MAX_TRACKED_KEYS + 25; i++) {
            limiter.recordFailure("203.0.113.1", "user" + i + "@example.test");
        }
        assertThat(limiter.trackedKeyCount()).isLessThanOrEqualTo(LoginRateLimiter.MAX_TRACKED_KEYS);
    }

    @Test
    @DisplayName("JwtTokenProvider fails fast on missing or weak JWT_SECRET")
    void shouldFailFastOnWeakOrMissingJwtSecret() {
        EduCloudProperties missing = new EduCloudProperties();
        assertThatThrownBy(() -> new JwtTokenProvider(missing))
                .isInstanceOf(IllegalStateException.class);

        EduCloudProperties shortKey = new EduCloudProperties();
        shortKey.getJwt().setSecret(Base64.getEncoder().encodeToString("short".getBytes(StandardCharsets.UTF_8)));
        assertThatThrownBy(() -> new JwtTokenProvider(shortKey))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("DocumentService rejects disguised HTML/binary uploads via magic-byte validation")
    void shouldRejectMismatchedFileSignatures() {
        User user = new User("u@example.test", "hash", "Test User");
        user.setId(1L);
        UserRepository userRepo = mock(UserRepository.class);
        when(userRepo.findById(1L)).thenReturn(Optional.of(user));

        DocumentService service = new DocumentService(
                mock(DocumentRepository.class),
                userRepo,
                mock(StudentRepository.class),
                mock(StorageService.class),
                mock(AccessControlService.class),
                mock(AuditLogService.class),
                new EduCloudProperties()
        );
        EduCloudUserPrincipal principal = new EduCloudUserPrincipal(1L, "u@example.test", "hash", "Test User", true, List.of());

        MockMultipartFile htmlAsPdf = new MockMultipartFile(
                "file", "report.pdf", "application/pdf",
                "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8)
        );
        assertThatThrownBy(() -> service.upload(htmlAsPdf, DocumentType.OTHER, null, principal, "127.0.0.1"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("signature");

        MockMultipartFile binAsTxt = new MockMultipartFile(
                "file", "notes.txt", "text/plain",
                new byte[]{0x4D, 0x5A, 0x00, 0x03}
        );
        assertThatThrownBy(() -> service.upload(binAsTxt, DocumentType.OTHER, null, principal, "127.0.0.1"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("application-prod.yml requires env vars with zero fallback secrets and excludes db/dev")
    @SuppressWarnings("unchecked")
    void shouldEnforceSafeProductionConfig() throws Exception {
        Yaml yaml = new Yaml();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("application-prod.yml")) {
            assertThat(in).isNotNull();
            Map<String, Object> root = yaml.load(in);
            Map<String, Object> spring = (Map<String, Object>) root.get("spring");
            Map<String, Object> ds = (Map<String, Object>) spring.get("datasource");
            assertThat(ds.get("url")).isEqualTo("${DB_URL}");
            assertThat(ds.get("username")).isEqualTo("${DB_USERNAME}");
            assertThat(ds.get("password")).isEqualTo("${DB_PASSWORD}");

            Map<String, Object> flyway = (Map<String, Object>) spring.get("flyway");
            assertThat(String.valueOf(flyway.get("locations"))).doesNotContain("db/dev");
            assertThat(flyway.get("clean-disabled")).isEqualTo(true);

            Map<String, Object> edu = (Map<String, Object>) root.get("educloud");
            Map<String, Object> jwt = (Map<String, Object>) edu.get("jwt");
            assertThat(jwt.get("secret")).isEqualTo("${JWT_SECRET}");
        }
    }

    @Test
    @DisplayName("DevAccountPasswordInitializer locks unset accounts and unlocks valid ones without enabling student50")
    void shouldBootstrapDevAccountsSafely() {
        User admin = new User("admin@educloud.dev", DevAccountPasswordInitializer.LOCKED_SENTINEL, "Admin");
        admin.setActive(false);
        admin.setRoles(Set.of(new Role(RoleName.ROLE_ADMIN, "Admin")));

        User student1 = new User("student@educloud.dev", DevAccountPasswordInitializer.LOCKED_SENTINEL, "S1");
        student1.setActive(false);
        student1.setRoles(Set.of(new Role(RoleName.ROLE_STUDENT, "Student")));

        User student50 = new User("student50@educloud.dev", DevAccountPasswordInitializer.LOCKED_SENTINEL, "S50");
        student50.setActive(false);
        student50.setRoles(Set.of(new Role(RoleName.ROLE_STUDENT, "Student")));

        UserRepository repo = mock(UserRepository.class);
        when(repo.findAll()).thenReturn(List.of(admin, student1, student50));
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);

        String studentRuntimePass = "St1!" + UUID.randomUUID();
        DevAccountPasswordInitializer init = new DevAccountPasswordInitializer(
                repo, encoder, "", "", studentRuntimePass
        );
        init.run(null);

        assertThat(admin.isActive()).isFalse();
        assertThat(admin.getPasswordHash()).isEqualTo(DevAccountPasswordInitializer.LOCKED_SENTINEL);
        assertThat(student1.isActive()).isTrue();
        assertThat(encoder.matches(studentRuntimePass, student1.getPasswordHash())).isTrue();
        assertThat(student50.isActive()).isFalse();
        assertThat(student50.getPasswordHash()).isEqualTo(DevAccountPasswordInitializer.LOCKED_SENTINEL);

        // Second run must be idempotent and NOT overwrite an already-changed password.
        String changedHash = encoder.encode("Chg1!" + UUID.randomUUID());
        student1.setPasswordHash(changedHash);
        DevAccountPasswordInitializer secondRun = new DevAccountPasswordInitializer(
                repo, encoder, "", "", "New1!" + UUID.randomUUID()
        );
        secondRun.run(null);
        assertThat(student1.getPasswordHash()).isEqualTo(changedHash);
    }
}
