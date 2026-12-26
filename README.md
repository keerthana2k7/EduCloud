# EduCloud — Cloud-Based Student Management System

![Status](https://img.shields.io/badge/Status-Modules%201%E2%80%936%20Complete-indigo)
![Java](https://img.shields.io/badge/Java-21%20target-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0%20%2F%20Flyway-4479A1?logo=mysql&logoColor=white)
![License](https://img.shields.io/badge/Purpose-Portfolio%20%2F%20Educational-slate)

A modular **Student Management System** REST API built with **Java 21 (bytecode target), Spring Boot 3.5.5, Spring Security 6 (JWT + refresh-token rotation), Spring Data JPA, MySQL 8, and Flyway migrations**.

> **Current Project Status:** The **Spring Boot backend** (Modules 1–5) and the **React + Vite + Tailwind frontend foundation & role dashboards** (Module 6) are implemented and verified (`29/29` backend tests passing, `npm run build` succeeding with `0` npm audit vulnerabilities).  
> **Full Module 7 frontend pages, Docker/Docker Compose, CI/CD, and AWS deployment are NOT yet implemented** — see [Planned Enhancements](#planned-enhancements) below. Track module progress in [TASKS.md](TASKS.md).

---

## Project Overview

Educational institutions often manage attendance, enrollments, marks, and student profiles across disconnected spreadsheets and paper registers. **EduCloud** provides a centralized, role-based, database-backed REST API that enforces authentication, authorization, data integrity, and auditability across three roles: **Administrator**, **Faculty**, and **Student**.

---

## Actual Technology Stack (Verified in Repository)

| Layer | Implemented Technologies |
|-------|--------------------------|
| **Backend** | Java 21 release target (tested locally on JDK 25), Spring Boot 3.5.16, Spring Web MVC, Spring Data JPA, Hibernate 6.6, Spring Security 6, Spring Boot Actuator, Bean Validation (Jakarta) |
| **Authentication** | `jjwt` 0.13.0 (HMAC-SHA JWT access tokens), BCrypt password hashing (cost 10), SHA-256-hashed rotating refresh tokens in HttpOnly cookies, double-submit CSRF on cookie-auth endpoints |
| **Database** | MySQL 8.0 JDBC driver (`mysql-connector-j`), Flyway migrations (`V1`–`V3` schema/roles/precision fix, `V99` dev-only seed with locked accounts unlocked via env vars) |
| **API Docs** | `springdoc-openapi-starter-webmvc-ui` 2.8.17 (Swagger UI disabled by default in `prod`) |
| **File Storage** | Strategy interface (`StorageService`) with working `LocalStorageService` (UUID keys, extension/MIME allowlist, path-traversal guard); `S3StorageService` is currently an **unwired adapter stub** |
| **Testing** | JUnit 5, Spring Boot Test, Spring Security Test, MockMvc, H2 in-memory DB (MySQL compatibility mode, test scope only) |

---

## Implemented Features (Verified from Source Code)

### Security & Authentication (`/api/v1/auth`)
- Stateless `Bearer` JWT access tokens + `HttpOnly`, `SameSite=Lax` refresh cookies scoped to `/api/v1/auth`.
- Refresh-token rotation stored as SHA-256 hashes in `refresh_tokens` with **reuse detection** (replaying a revoked token revokes all active sessions for that user and logs `TOKEN_REUSE_DETECTED`).
- Double-submit cookie CSRF (`X-XSRF-TOKEN`) enforced strictly on cookie-authenticated endpoints (`POST /refresh`, `POST /logout`).
- Sliding-window login rate limiter keyed by IP + email returning `429 Too Many Requests`.
- Environment-driven CORS allowlist, security headers (`X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`), and JSON `401`/`403` responses.
- Centralized `@RestControllerAdvice` (`GlobalExceptionHandler`) preventing stack-trace leaks, plus immutable `audit_logs` recording.
- Method-level RBAC (`@PreAuthorize`) and centralized IDOR ownership checks (`AccessControlService`).

### Academic Management APIs
- **Departments (`/api/v1/departments`):** List (`activeOnly`), lookup, admin create/update with normalized codes and `409 Conflict` duplicate guards, soft deactivation.
- **Students (`/api/v1/students`):** Paginated search/filter/sort with allowlisted sort properties, admin account+profile creation, updates, soft deactivation (disables login and revokes refresh tokens), student self-service (`GET/PATCH /me`), and ownership-protected `GET /{id}`.
- **Faculty (`/api/v1/faculty`):** Paginated search/filter/sort, admin CRUD, soft deactivation, profile routes (`/me`, `/me/courses`), and course assignment/unassignment with duplicate and cross-faculty checks.
- **Courses (`/api/v1/courses`):** Paginated search/filter/sort, enriched responses (enrolled student count + assigned faculty), admin CRUD, and soft deactivation.

### Academic Operations, Analytics & Auditing
- **Enrollments (`/api/v1/enrollments`):** Duplicate-safe enrollment, status transitions (`ENROLLED`, `DROPPED`, `COMPLETED`), soft drop, and ownership-protected queries.
- **Attendance (`/api/v1/attendance`):** Single & bulk marking with duplicate prevention (`overwriteExisting` option), `BigDecimal` percentage calculation, and `< 75%` low-attendance warning endpoints.
- **Examinations & Marks (`/api/v1/examinations`, `/api/v1/marks`):** Exam bounds validation (`passingMarks <= maxMarks`), single & bulk marks entry, server-side 10-point CBCS grading (`O`, `A+`, `A`, `B+`, `B`, `C`, `F` using `BigDecimal`), and weighted SGPA/CGPA transcripts.
- **Announcements (`/api/v1/announcements`):** Role-, department-, and course-scoped visibility; faculty publishing restricted to assigned courses.
- **Documents (`/api/v1/documents`):** Local disk storage backend with UUID keys, extension/content-type allowlist, path-traversal protection, `Content-Disposition: attachment` + `X-Content-Type-Options: nosniff` downloads, and ownership checks.
- **Dashboards (`/api/v1/dashboard/*`):** Role-specific KPI and chart summary payloads for Admin, Faculty, and Student.
- **Reports & CSV Exports (`/api/v1/reports`):** Admin analytics and RFC-4180 CSV exports (students, attendance warnings, exam marks) with spreadsheet formula-injection neutralization.
- **Audit Logs (`/api/v1/audit-logs`):** Paginated Admin-only reader for security and administrative events.

---

## Current Architecture

```mermaid
flowchart LR
    C[REST Client / Swagger UI] -->|HTTPS / Bearer JWT + XSRF Cookie| API[Spring Boot 3.5.5 Backend]
    API -->|Spring Data JPA + Flyway| DB[(MySQL 8.0)]
    API -->|LocalStorageService| FS[(Local Disk ./uploads)]
```

Additional architecture details and database design notes are documented in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md). *(Note: those design docs describe the full target system including planned frontend, Docker, and AWS components.)*

---

## Project Directory Structure

```text
EduCloud/
├── backend/
│   ├── .mvn/wrapper/maven-wrapper.properties
│   ├── pom.xml                                  # Spring Boot 3.5.5, Java 21 target
│   └── src/
│       ├── main/
│       │   ├── java/com/educloud/
│       │   │   ├── EduCloudApplication.java
│       │   │   ├── audit/                       # AuditLogService
│       │   │   ├── config/                      # SecurityConfig, OpenApiConfig, EduCloudProperties
│       │   │   ├── controller/                  # 14 REST controllers (/api/v1/*)
│       │   │   ├── dto/                         # Request/response records
│       │   │   ├── entity/                      # 15 JPA entities + 10 domain enums
│       │   │   ├── exception/                   # Custom exceptions & GlobalExceptionHandler
│       │   │   ├── mapper/                      # Entity-to-DTO mappers
│       │   │   ├── repository/                  # 15 Spring Data JPA repositories
│       │   │   ├── security/                    # JWT, CSRF, rate limiter, AccessControlService
│       │   │   ├── service/                     # Domain, CBCS grading, analytics & CSV services
│       │   │   ├── storage/                     # StorageService (LocalStorageService + S3 stub)
│       │   │   └── util/                        # TokenHashUtil, ClientIpUtil, PaginationUtil, CsvUtil
│       │   └── resources/
│       │       ├── application.yml              # Shared config (no default active profile)
│       │       ├── application-dev.yml          # Dev profile (mandatory env vars for creds/JWT)
│       │       ├── application-prod.yml         # Prod profile (excludes db/dev, Swagger off)
│       │       └── db/
│       │           ├── migration/
│       │           │   ├── V1__init_schema.sql  # 16 normalized MySQL 8 tables
│       │           │   ├── V2__seed_roles.sql   # Core RBAC roles
│       │           │   └── V3__widen_grade_point_precision.sql
│       │           └── dev/
│       │               └── V99__seed_dev_data.sql  # Dev-only fictional dataset
│       └── test/
│           ├── java/com/educloud/
│           │   ├── controller/                  # Management & Operations MockMvc tests
│           │   ├── repository/                  # JPA repository & constraint tests
│           │   ├── security/                    # JWT, rate limiter & Auth MockMvc tests
│           │   └── service/                     # GradeCalculationService unit tests
│           └── resources/application-test.yml   # Isolated H2 MySQL-mode test config
├── docs/
│   ├── ARCHITECTURE.md                          # Target architecture & ADRs
│   └── DATABASE_DESIGN.md                       # Schema documentation & CBCS grading policy
├── .env.example                                 # Safe environment variable template
├── .gitignore                                   # Secret & build artifact exclusions
├── .gitleaks.toml                               # Local secret-scanning ruleset
├── TASKS.md                                     # Daily module tracker
└── README.md
```

---

## Local Installation & Secure Environment Setup (Windows PowerShell)

### Prerequisites
- **Java 21+** (developed/tested locally with JDK 25 targeting Java 21 bytecode)
- **Maven 3.9+**
- **MySQL 8.0**

### 1. Clone and Configure Environment Variables

```powershell
git clone https://github.com/keerthana2k7/EduCloud.git
cd EduCloud
Copy-Item .env.example .env
```

Generate a fresh Base64-encoded 256-bit `JWT_SECRET` (never reuse committed or sample keys):

```powershell
[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
```

Set the mandatory environment variables in your shell session before starting the backend (missing `DB_USERNAME`, `DB_PASSWORD`, or `JWT_SECRET` causes startup to fail safely):

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:DB_URL = "jdbc:mysql://localhost:3306/educloud?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "<your_mysql_user>"
$env:DB_PASSWORD = "<your_strong_mysql_password>"
$env:JWT_SECRET = "<your_generated_base64_secret>"
# Optional: unlock seeded dev accounts (accounts stay locked if unset)
$env:DEV_ADMIN_PASSWORD = "<your_local_dev_admin_password>"
$env:DEV_FACULTY_PASSWORD = "<your_local_dev_faculty_password>"
$env:DEV_STUDENT_PASSWORD = "<your_local_dev_student_password>"
```

### 2. Database Setup (MySQL 8.0)

Create an empty database using a least-privilege application account (do **not** run the app as MySQL `root`):

```sql
CREATE DATABASE educloud CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'educloud_user'@'localhost' IDENTIFIED BY '<strong_password>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
  ON educloud.* TO 'educloud_user'@'localhost';
FLUSH PRIVILEGES;
```

Flyway runs `V1__init_schema.sql`, `V2__seed_roles.sql`, and `V3__widen_grade_point_precision.sql` automatically on startup. When `SPRING_PROFILES_ACTIVE=dev`, `db/dev/V99__seed_dev_data.sql` also loads fictional sample data (excluded from `prod`).

### 3. Run the Backend

```powershell
cd backend
mvn spring-boot:run
```

> **Security Note:** Never store real passwords, database credentials, or JWT secrets in `application*.yml`, `README.md`, or Git commits. `application.yml` intentionally sets **no default active profile** so production deployments must explicitly set `SPRING_PROFILES_ACTIVE=prod`.

---

## API Documentation

When running in `dev` profile (or with `SWAGGER_ENABLED=true`):
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
- **Health Check:** `http://localhost:8080/actuator/health`

In `prod` profile, Swagger/OpenAPI endpoints are **disabled by default** (`SWAGGER_ENABLED=false`).

### Core Endpoint Groups
| Prefix | Purpose |
|--------|---------|
| `/api/v1/auth/*` | CSRF cookie, login, rotating refresh, logout, `/me`, change-password |
| `/api/v1/departments` | Department CRUD & soft deactivation |
| `/api/v1/students` | Paginated directory, self-profile (`/me`), ownership-protected reads |
| `/api/v1/faculty` | Paginated directory, profiles, course assignments |
| `/api/v1/courses` | Course catalog CRUD with enrolled count & assigned faculty |
| `/api/v1/enrollments` | Duplicate-safe course enrollments & status updates |
| `/api/v1/attendance` | Single/bulk marking, summaries, `< 75%` warnings |
| `/api/v1/examinations` & `/api/v1/marks` | Assessments, CBCS grading, SGPA/CGPA transcripts |
| `/api/v1/announcements` | Role/department/course-scoped notices |
| `/api/v1/documents` | Validated upload/download/delete (local disk in dev) |
| `/api/v1/dashboard/*` | Admin, Faculty & Student dashboard KPIs |
| `/api/v1/reports/*` | Analytics & formula-safe CSV exports |
| `/api/v1/audit-logs` | Admin-only paginated audit trail |

---

## Testing Instructions

Run the automated backend test suite (uses H2 in-memory MySQL compatibility mode — no local MySQL required):

```powershell
cd backend
mvn test
```

> **JDK 25 Note:** On JDK 25, passing `-DargLine="-javaagent:<path-to-mockito-core-5.17.0.jar>"` avoids Mockito dynamic self-attach stalls/warnings.

Latest verified test run: **`29/29` passed** (`0` failures, `0` errors) across:
- `AcademicManagementIntegrationTest` (`4/4`)
- `AcademicOperationsIntegrationTest` (`3/3`)
- `AuthSecurityIntegrationTest` (`5/5`)
- `EduCloudRepositoryTest` (`4/4`)
- `JwtTokenProviderTest` (`3/3`)
- `LoginRateLimiterTest` (`1/1`)
- `SecurityHardeningTest` (`6/6`)
- `GradeCalculationServiceTest` (`3/3`)

### Security Policy & Local Hooks

See [SECURITY.md](SECURITY.md) for responsible disclosure and security practices. Install the version-controlled pre-commit secret-scanning hook locally:

```powershell
.\scripts\install-hooks.ps1
```

---

## Planned Enhancements

The following roadmap items are **NOT yet implemented**:
- **Frontend CRUD & Detail Pages (Module 7):** Full Admin, Faculty, and Student operational pages (directories, attendance marking grid, marks entry, CSV download UI, and printable transcripts).
- **Containerization (Module 8):** Backend/frontend multi-stage `Dockerfile`s, `nginx/nginx.conf`, and `docker-compose.yml`.
- **QA & Security Hardening (Module 9):** Testcontainers MySQL integration tests, frontend Vitest suite, magic-byte file verification, distributed rate limiting (Redis), and dependency CVE scanning.
- **Cloud Deployment & CI/CD (Module 10):** AWS S3 SDK v2 wiring (`S3StorageService` with IAM Instance Profile / default credential chain), EC2 + RDS MySQL + private S3 + CloudWatch deployment, GitHub Actions CI/CD, and Postman collection.
