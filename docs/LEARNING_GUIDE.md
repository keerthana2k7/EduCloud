# EduCloud — Developer Learning Guide

This guide walks through how **EduCloud** fits together from database row to React pixel, so you can confidently explain, extend, and debug every layer.

---

## 1. End-to-End Request Flow

```text
React Page (e.g. FacultyMarkAttendancePage.jsx)
  └─▶ operationsService.js (attendanceService.markBulk)
        └─▶ api.js (attaches in-memory Bearer JWT, handles 401 silent refresh)
              └─▶ Vite Dev Proxy (:5173) / Nginx (:80)
                    └─▶ JwtAuthenticationFilter (validates signature & sets SecurityContext)
                          └─▶ AttendanceController (@PreAuthorize + @Valid DTO)
                                └─▶ AttendanceService (@Transactional + ownership check)
                                      └─▶ AttendanceRepository (Spring Data JPA, parameterized SQL)
                                            └─▶ MySQL 8.0 (Flyway-managed schema)
```

---

## 2. Core Concepts You'll Practice in This Repo

### Backend (Java 21 + Spring Boot 3.5.16)
- **Layered Architecture:** `controller` handles HTTP/validation, `service` owns transactions & authorization, `repository` executes JPA queries, `dto` shapes public contracts (never expose `@Entity` directly).
- **Dual-Token Security:** Short-lived JWT access tokens (`jjwt 0.13.0`) kept in **JS memory**, plus opaque refresh tokens stored as **SHA-256 hashes** in `refresh_tokens` inside an `HttpOnly`, `SameSite=Lax` cookie. Rotating tokens detect replay (`TOKEN_REUSE_DETECTED`) and revoke all sessions for that user.
- **Double-Submit CSRF:** Only cookie-authenticated endpoints (`POST /refresh`, `POST /logout`) require `X-XSRF-TOKEN` matching the `XSRF-TOKEN` cookie.
- **IDOR Prevention:** `AccessControlService` checks ownership on every `/students/{id}`, `/faculty/{id}`, `/attendance/student/{id}`, `/marks/student/{id}`, and document route.
- **Financial/Academic Precision:** `GradeCalculationService` computes percentages, CBCS letter grades (`O` to `F`), and weighted SGPA/CGPA using `BigDecimal` (no floating-point rounding drift).
- **Defensive File Uploads:** `DocumentService` validates size, extension, MIME type, AND **magic bytes**, stores files under random UUID keys, blocks path traversal in `LocalStorageService`, and forces `Content-Disposition: attachment` downloads.
- **Database Evolution:** Flyway separates `db/migration` (safe in all envs) from `db/dev` (`V99__seed_dev_data.sql`, excluded in `prod`). Hibernate runs with `ddl-auto=validate`.

### Frontend (React 18 + Vite 6 + Tailwind CSS 3)
- **Single-Flight Silent Refresh:** `src/services/api.js` shares one in-flight `refreshPromise` across concurrent `401` responses so parallel API calls never replay a rotated cookie.
- **Role-Aware Routing:** `ProtectedRoute` checks `initializing`, `isAuthenticated`, and `hasRole()` before rendering Admin, Faculty, or Student layouts.
- **Safe Downloads & Print:** Authenticated CSVs/documents download via Axios `responseType: 'blob'` + `extractSafeFilename()`. Printable transcripts use `@media print` CSS rules to hide chrome cleanly.
- **Automated Testing:** Vitest + `happy-dom` + React Testing Library verify utilities, route guards, table keys, and login validation (`npm test`).

### Infrastructure & DevOps
- **Multi-Stage Docker Builds:** Smaller runtime images (`eclipse-temurin:21-jre-alpine` non-root user; `nginx:1.27-alpine` static SPA).
- **Edge Reverse Proxy:** `nginx/nginx.conf` routes `/api/` and `/actuator/health` to `backend:8080`, `/` to `frontend:80`, and **overwrites** `X-Forwarded-For` with `$remote_addr` to prevent login rate-limit spoofing.
- **CI/CD & Secret Hygiene:** `.github/workflows/ci.yml` chains Gitleaks → backend tests → frontend audit/tests/build → Docker image verification → manual-approval EC2 deploy.

---

## 3. Recommended Reading Order Inside the Repo

1. `backend/src/main/resources/db/migration/V1__init_schema.sql` — 16-table schema & unique constraints.
2. `backend/src/main/java/com/educloud/config/SecurityConfig.java` — stateless filter chain, CSRF matcher, headers, CORS.
3. `backend/src/main/java/com/educloud/service/AuthService.java` & `RefreshTokenService.java` — rotation & reuse detection.
4. `backend/src/main/java/com/educloud/service/GradeCalculationService.java` — CBCS math.
5. `backend/src/main/java/com/educloud/service/DocumentService.java` — magic-byte upload defense.
6. `frontend/src/services/api.js` & `frontend/src/context/AuthContext.jsx` — client auth lifecycle.
7. `docker-compose.yml` & `nginx/nginx.conf` — container networking & edge proxy.

---

## 4. Suggested Next Exercises

1. Test `S3StorageService` against a real private S3 bucket (using an EC2 IAM Instance Profile) or LocalStack.
2. Add a Testcontainers MySQL 8 integration test class once Docker Desktop is running.
3. Replace the in-memory `LoginRateLimiter` with Redis for horizontal scaling across multiple backend instances.
4. Add pagination and exam-filter controls to `FacultyAttendanceHistoryPage.jsx`.
