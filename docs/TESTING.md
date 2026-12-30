# EduCloud — Automated Testing & Security Verification Report

**Date of latest run:** 2026-12-30  
**Backend:** Java 25 (targeting Java 21 bytecode), Spring Boot `3.5.16`, JUnit 5, Spring Boot Test, MockMvc, H2 (MySQL compatibility mode)  
**Frontend:** Node `v20.18.0`, Vitest `5.1.2`, `happy-dom` `21.0.4`, React Testing Library `16.3.0`  
**Secret Scanner:** Gitleaks (`gitleaks.exe`) with `.gitleaks.toml`

---

## 1. Summary of Verified Results

| Suite | Command | Result | Duration |
|-------|---------|--------|----------|
| **Backend (JUnit 5 + MockMvc + Mockito)** | `mvn -B test` (in `backend/`) | **33 passed, 3 skipped, 0 failed, 0 errors** (`36` total) | `8m 14s` *(incl. AWS SDK/TC download)* |
| **Frontend (Vitest + RTL)** | `npm test` (in `frontend/`) | **5 files / 17 tests passed, 0 failed** | `34.78s` |
| **Secret Scan (Working Tree)** | `gitleaks detect --source . --no-git --config .gitleaks.toml --redact` | **~2.75 MB scanned, no leaks found** | `1.33s` |
| **Secret Scan (Full Git History)** | `gitleaks detect --source . --config .gitleaks.toml --redact` | **12 commits scanned (~1.30 MB), no leaks found** | `3.09s` |
| **Frontend Dependency Audit** | `npm audit --audit-level=low` (in `frontend/`) | **0 vulnerabilities** | — |
| **Testcontainers (MySQL 8)** | `MySqlTestcontainersIntegrationTest` | **Compiled; 3 tests skipped** (`disabledWithoutDocker = true`) | — |

---

## 2. Backend Test Breakdown (`mvn -B test`)

| Test Class | Tests | Failures | Errors | Elapsed | Focus |
|------------|:-----:|:--------:|:------:|:-------:|-------|
| `com.educloud.controller.AcademicManagementIntegrationTest` | 4 | 0 | 0 | `121.6 s` | Departments, students, faculty & courses RBAC, IDOR, validation |
| `com.educloud.controller.AcademicOperationsIntegrationTest` | 3 | 0 | 0 | `10.04 s` | Enrollments, attendance, exams, marks, CSV reports |
| `com.educloud.integration.MySqlTestcontainersIntegrationTest` | 3 *(skipped)* | 0 | 0 | `0.006 s` | Real MySQL 8 Flyway (`V1`–`V3`), `grade_point` precision, auth check — skipped without Docker |
| `com.educloud.repository.EduCloudRepositoryTest` | 4 | 0 | 0 | `3.645 s` | JPA mappings, unique constraints & aggregations |
| `com.educloud.security.AuthSecurityIntegrationTest` | 5 | 0 | 0 | `4.156 s` | Login, refresh rotation, reuse detection, CSRF, logout |
| `com.educloud.security.JwtTokenProviderTest` | 3 | 0 | 0 | `0.021 s` | JWT signing, parsing & expiry validation |
| `com.educloud.security.LoginRateLimiterTest` | 1 | 0 | 0 | `0.006 s` | Sliding-window login throttling (`429`) |
| `com.educloud.security.SecurityHardeningTest` | 6 | 0 | 0 | `1.543 s` | Proxy IP trust, rate-limit eviction, magic-byte validation, headers, dev-seed lock |
| `com.educloud.service.GradeCalculationServiceTest` | 3 | 0 | 0 | `0.046 s` | 10-point CBCS grading & weighted SGPA/CGPA |
| `com.educloud.storage.S3StorageServiceTest` | 4 | 0 | 0 | `2.500 s` | AWS SDK v2 upload (SSE-AES256, UUID key), download, delete, presigned attachment URLs & validation |
| **Total** | **36 (33 run, 3 skipped)** | **0** | **0** | **8m 14s** | **`BUILD SUCCESS`** |

*(Expected negative-path logs such as unique-index violation `23505` in `EduCloudRepositoryTest` and missing `DEV_ADMIN_PASSWORD` warning in `SecurityHardeningTest` come from tests intentionally asserting constraint enforcement and locked dev accounts.)*

---

## 3. Frontend Test Breakdown (`npm test`)

| Test File | Tests | Elapsed | Coverage |
|-----------|:-----:|:-------:|----------|
| `src/test/format.test.js` | 6 | `58ms` | `cn`, role precedence, dashboard path mapping, `%`/`GPA`/initials, API error extraction, cookie parsing |
| `src/test/download.test.js` | 2 | `50ms` | Safe `Content-Disposition` filename extraction (path-traversal stripping, malformed URI handling), byte formatting |
| `src/test/DataTable.test.jsx` | 2 | `168ms` | Composite function `keyField` rendering & empty state |
| `src/test/ProtectedRoute.test.jsx` | 4 | `215ms` | Initializing loader, unauthenticated `/login` redirect, unauthorized `/unauthorized` redirect, authorized outlet |
| `src/test/LoginPage.test.jsx` | 3 | `4304ms` | Empty credential validation, role-scoped post-login redirect, server error display |
| **Total** | **17** | **`34.78s`** | **All 5 test files passed** |

---

## 4. Security Review Checklist

| Area | Check Performed | Result |
|------|-----------------|--------|
| **IDOR & RBAC** | Reviewed all `@PathVariable`, `@PreAuthorize`, and `accessControlService.requireCanView*` usages across `backend/src/main/java/com/educloud/controller/` | **Pass** — Mutations gated by role; student/faculty reads enforce ownership checks |
| **SQL Injection** | Scanned `backend/src/main/java/` for `nativeQuery`, `createNativeQuery`, `createQuery(`, `JdbcTemplate`, `EntityManager` | **Pass** — Zero raw/concatenated SQL queries; parameterized JPQL/Spring Data only |
| **XSS / Unsafe DOM Sinks** | Scanned `frontend/src/` for `dangerouslySetInnerHTML`, `innerHTML`, `outerHTML`, `document.write`, `eval(`, `new Function`, `window.open` | **Pass** — Zero matches |
| **Token Storage & CSRF** | Verified access token lives in JS memory only (`api.js`); `HttpOnly` refresh cookie + double-submit `X-XSRF-TOKEN` enforced on `/refresh` & `/logout` | **Pass** — `localStorage` used exclusively for `educloud-theme` |
| **Upload Validation** | Verified `DocumentService.validateFile()` + `validateMagicBytes()` + UUID keys + `Content-Disposition: attachment` | **Pass** — Extension, MIME, size, and file signature checks enforced |
| **Secret Scanning** | Executed `gitleaks detect --source . --config .gitleaks.toml --redact` | **Pass** — 12 commits scanned (~1.30 MB), `no leaks found` |
| **Frontend Dependencies** | Executed `npm audit` after upgrading `vitest` & switching `jsdom` → `happy-dom` | **Pass** — `0 vulnerabilities` |

---

## 5. Defects Found & Fixed During Module 9 & CI Investigation

1. **Duplicate React row key bug (`AdminAttendancePage`, `FacultyReportsPage`):** Both tables passed `keyField="studentId"` for low-attendance warning rows, which collide whenever a single student has warnings across multiple courses.
   - **Fix:** Extended [`DataTable.jsx`](../frontend/src/components/ui/DataTable.jsx) to accept a function `keyField` and switched both pages to ``(r) => `${r.studentId}-${r.courseId}` ``. Covered by `DataTable.test.jsx`.
2. **Malformed/unsafe `Content-Disposition` filename handling (`frontend/src/utils/download.js`):** `decodeURIComponent()` was unguarded (could throw `URIError` on malformed headers) and did not strip directory separators.
   - **Fix:** Extracted `extractSafeFilename()` with `try/catch`, path-separator stripping, and CR/LF removal. Covered by `download.test.js`.
3. **Frontend dev-dependency vulnerabilities & Node 20 compatibility:** Initial `vitest@3` + `jsdom@26` install reported 5 audit advisories (1 moderate, 2 high, 2 critical), and `jsdom@31` failed on Node `20.18.0` with `ERR_REQUIRE_ESM`.
   - **Fix:** Upgraded to `vitest@5.1.2` and switched test environment to `happy-dom@21.0.4` → **`0 vulnerabilities`** and all 17 tests passing.
4. **Hibernate 6.6 schema-validation mismatch on `refresh_tokens` (CI run `52681121956`, commit `935a56d`):** Against real MySQL 8.0 (`V1__init_schema.sql`), Hibernate failed startup with `Schema-validation: wrong column type encountered in column [replaced_by_token_hash] in table [refresh_tokens]; found [char (Types#CHAR)], but expecting [varchar(64) (Types#VARCHAR)]` (and `token_hash` had the identical `CHAR(64)` mismatch; confirmed the only two `CHAR(...)` columns across all Flyway migrations).
   - **Fix:** Annotated both `tokenHash` and `replacedByTokenHash` in [`RefreshToken.java`](../backend/src/main/java/com/educloud/entity/RefreshToken.java) with `@JdbcTypeCode(SqlTypes.CHAR)`, preserving column names, `length = 64`, uniqueness, nullability, and rotation/reuse behavior without touching applied Flyway migrations.
   - **Local post-fix verification (2026-12-30):** Backend `mvn -B test` → `33 passed, 3 skipped (Testcontainers w/o Docker), 0 failures, 0 errors` (`33.917 s`, including `AuthSecurityIntegrationTest` 5/5 on H2); Frontend `npm test` → `5 files / 17 tests passed` (`12.68 s`); Gitleaks working-tree scan → `no leaks found` (`~2.96 MB`). Real MySQL 8 Testcontainers `36/36` verification awaits push approval and GitHub Actions execution.

---

## 6. How to Re-Run Locally

```powershell
# Backend tests (no MySQL required — H2 MySQL mode)
cd backend
mvn -B test

# Frontend tests
cd frontend
npm test

# Secret scan
gitleaks detect --source . --config .gitleaks.toml --redact
```

> **Note:** Testcontainers MySQL 8 integration tests and live `docker compose up --build` verification remain pending until Docker Desktop is started.
