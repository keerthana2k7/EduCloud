package com.educloud.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full MySQL 8.0 Testcontainers integration verification covering real Flyway migrations
 * (V1–V3), schema precision, seeded RBAC roles, and HTTP security endpoints.
 *
 * <p>Automatically skipped when Docker Engine is unavailable ({@code disabledWithoutDocker = true})
 * so local builds and non-Docker environments remain green; executes automatically on Docker-enabled
 * developer hosts and GitHub Actions {@code ubuntu-latest} runners.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class MySqlTestcontainersIntegrationTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("educloud_tc")
            .withUsername("educloud_tc_user")
            .withPassword(java.util.UUID.randomUUID().toString());

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        registry.add("spring.flyway.locations", () -> "classpath:db/migration");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("educloud.jwt.secret", () -> "dGVzdC1vbmx5LTI1Ni1iaXQtc2VjcmV0LWtleS1mb3ItZWR1Y2xvdWQtanVuaXQtdGVzdHM=");
        registry.add("educloud.storage.type", () -> "local");
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void flywayCreatesAll16TablesAndSeedsCoreRoles() {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name <> 'flyway_schema_history'",
                String.class
        );
        assertThat(tables).contains(
                "users", "roles", "user_roles", "refresh_tokens", "audit_logs",
                "departments", "students", "faculty", "courses", "faculty_courses",
                "enrollments", "attendance", "examinations", "marks", "announcements", "documents"
        );
        assertThat(tables).hasSize(16);

        Integer roleCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM roles", Integer.class);
        assertThat(roleCount).isEqualTo(3);
    }

    @Test
    void gradePointColumnSupportsTenPointZeroZeroPrecision() {
        Integer precision = jdbcTemplate.queryForObject(
                "SELECT numeric_precision FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'marks' AND column_name = 'grade_point'",
                Integer.class
        );
        Integer scale = jdbcTemplate.queryForObject(
                "SELECT numeric_scale FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'marks' AND column_name = 'grade_point'",
                Integer.class
        );
        assertThat(precision).isEqualTo(4);
        assertThat(scale).isEqualTo(2);
        assertThat(new BigDecimal("10.00")).isEqualByComparingTo("10.00");
    }

    @Test
    void csrfAndUnauthenticatedEndpointsBehaveCorrectlyAgainstRealMySql() throws Exception {
        mockMvc.perform(get("/api/v1/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(get("/api/v1/dashboard/admin"))
                .andExpect(status().isUnauthorized());
    }
}
