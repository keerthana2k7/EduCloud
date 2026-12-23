package com.educloud.security;

import com.educloud.config.EduCloudProperties;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    private EduCloudProperties propsWithSecret(String base64Secret, long expMs) {
        EduCloudProperties props = new EduCloudProperties();
        props.getJwt().setSecret(base64Secret);
        props.getJwt().setIssuer("educloud-test");
        props.getJwt().setAccessExpirationMs(expMs);
        return props;
    }

    @Test
    @DisplayName("Generates valid HS256 JWT containing userId, email, and roles")
    void shouldGenerateAndParseToken() {
        String secret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
        JwtTokenProvider provider = new JwtTokenProvider(propsWithSecret(secret, 60_000L));

        EduCloudUserPrincipal principal = new EduCloudUserPrincipal(
                42L, "student@educloud.dev", "hash", "Ananya Rao", true,
                List.of(new SimpleGrantedAuthority("ROLE_STUDENT"))
        );

        String token = provider.generateAccessToken(principal);
        assertThat(provider.isValid(token)).isTrue();

        Claims claims = provider.parseAndValidate(token);
        assertThat(claims.getSubject()).isEqualTo("student@educloud.dev");
        assertThat(provider.extractUserId(claims)).isEqualTo(42L);
        assertThat(provider.extractRoles(claims)).containsExactly("ROLE_STUDENT");
    }

    @Test
    @DisplayName("Rejects tampered tokens and expired tokens")
    void shouldRejectTamperedOrExpiredToken() {
        String secret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes());
        JwtTokenProvider provider = new JwtTokenProvider(propsWithSecret(secret, 60_000L));
        EduCloudUserPrincipal principal = new EduCloudUserPrincipal(
                1L, "admin@educloud.dev", "hash", "Admin", true,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
        String token = provider.generateAccessToken(principal);
        assertThat(provider.isValid(token + "tampered")).isFalse();

        JwtTokenProvider expiredProvider = new JwtTokenProvider(propsWithSecret(secret, -1000L));
        String expired = expiredProvider.generateAccessToken(principal);
        assertThat(provider.isValid(expired)).isFalse();
    }

    @Test
    @DisplayName("Refuses to initialize with a key shorter than 256 bits")
    void shouldRejectShortSecret() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes());
        assertThatThrownBy(() -> new JwtTokenProvider(propsWithSecret(shortSecret, 60_000L)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("256 bits");
    }
}
