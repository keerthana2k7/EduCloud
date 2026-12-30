# EduCloud — Interview Preparation (30 Project-Based Q&As)

Focused on the real architecture, security controls, database design, frontend patterns, and DevOps trade-offs implemented in **EduCloud**.

---

## Architecture & System Design

**1. Why did you choose a modular monolith over microservices?**  
A modular monolith delivers clean domain boundaries (`controller → service → repository`) with ACID transactions across enrollments, attendance, marks, and audit logs inside one MySQL 8 database, while running cost-effectively on a single EC2 instance without distributed-transaction or service-mesh overhead.

**2. How does EduCloud prevent leaking internal JPA entities in REST responses?**  
Every controller returns Java `record` DTOs mapped via dedicated mapper/service methods. Entities never cross the controller boundary, preventing password-hash leaks, circular JSON serialization, and brittle API coupling.

**3. Why is `spring.jpa.hibernate.ddl-auto` set to `validate` instead of `update`?**  
Flyway owns schema evolution deterministically (`V1`–`V3`). Hibernate `validate` verifies entity mappings match the database without silently mutating production tables.

**4. Why separate `db/migration` from `db/dev`?**  
So fictional seed data (`V99__seed_dev_data.sql`) can never be applied in `prod`, where `application-prod.yml` restricts Flyway to `classpath:db/migration`.

**5. How does the storage layer stay cloud-ready without locking dev machines into AWS?**  
Via a `StorageService` strategy interface selected by `@ConditionalOnProperty("educloud.storage.type")`: `LocalStorageService` handles local dev/tests while `S3StorageService` integrates AWS SDK v2 (`S3Client` + `S3Presigner` with `DefaultCredentialsProvider` and SSE-AES256 encryption).

---

## Security & Authentication

**6. Why store JWT access tokens in JavaScript memory instead of `localStorage`?**  
`localStorage` is readable by any injected XSS script. Keeping the short-lived access token (15 min) in memory limits blast radius while the `HttpOnly` refresh cookie restores sessions silently across page reloads.

**7. How does refresh-token rotation with reuse detection work in EduCloud?**  
Each refresh token is stored as a SHA-256 hash in `refresh_tokens`. On `POST /api/v1/auth/refresh`, the old row is revoked (`replaced_by_token_hash`) and a new pair is issued. Replaying an already-revoked token triggers `TOKEN_REUSE_DETECTED`, revoking all active sessions for that user.

**8. Why hash refresh tokens with SHA-256 in the database?**  
Refresh tokens are high-entropy opaque strings, so a fast cryptographic hash (`SHA-256`) prevents raw token replay even if the database is leaked, without BCrypt latency on every refresh.

**9. Why is CSRF protection enabled only on `/refresh` and `/logout`?**  
Most endpoints authenticate with an explicit `Authorization: Bearer` header, which browsers never send automatically cross-site. Only `/refresh` and `/logout` rely on an ambient `HttpOnly` cookie, so double-submit `X-XSRF-TOKEN` is scoped precisely to them.

**10. What prevents concurrent `401` responses from triggering false token reuse detection?**  
`frontend/src/services/api.js` implements **single-flight refresh**: concurrent failing requests await the same in-flight `refreshPromise`, so only one rotation request hits the backend.

**11. How do you prevent IDOR (Insecure Direct Object Reference) attacks?**  
Method-level `@PreAuthorize` enforces coarse RBAC, and `AccessControlService` validates resource ownership in the service layer (e.g., `requireCanViewStudent`, `requireCanViewFaculty`, `requireCanManageCourse`). Tampering with URL IDs returns `403 Forbidden`.

**12. How does login rate limiting work, and why is proxy header trust configurable?**  
`LoginRateLimiter` enforces a sliding window keyed by client IP + normalized email, returning `429 Too Many Requests`. `ClientIpUtil` ignores `X-Forwarded-For` unless `TRUST_PROXY_HEADERS=true`, preventing attackers from spoofing IPs directly against the app. At the Nginx edge, `proxy_set_header X-Forwarded-For $remote_addr;` overwrites any client-supplied header.

**13. What would you change about `LoginRateLimiter` for multi-instance production scaling?**  
Replace the in-memory map with a shared **Redis** sliding-window or token-bucket counter so rate limits apply consistently across all backend replicas.

**14. How are dev seed accounts protected from publicly known passwords?**  
`V99__seed_dev_data.sql` stores a non-BCrypt sentinel (`LOCKED_SET_VIA_DEV_ENV_BOOTSTRAP`) and leaves accounts inactive. `DevAccountPasswordInitializer` (active only under `@Profile("dev")`) unlocks them strictly from `DEV_*_PASSWORD` environment variables.

**15. How do you defend against malicious file uploads?**  
`DocumentService` validates max size (5 MB), allowlisted extensions, MIME types, and **file magic bytes** (`%PDF`, PNG/JPEG/WEBP signatures, OLE2/ZIP, safe plain text). Files are saved under random UUID keys with path-traversal guards and downloaded as `Content-Disposition: attachment` with `X-Content-Type-Options: nosniff`.

**16. How do CSV exports prevent spreadsheet formula injection?**  
`CsvUtil` neutralizes cell values starting with formula characters (`=`, `+`, `-`, `@`, etc.) before emitting RFC-4180 CSV rows.

---

## Database, Domain Logic & Backend Engineering

**17. Why use soft deactivation (`INACTIVE` / `DROPPED`) instead of hard deletes?**  
Preserves referential integrity for historical attendance, enrollments, exam transcripts, and audit logs. Deactivating a student or faculty member also disables login and revokes active refresh tokens.

**18. Why did you add `V3__widen_grade_point_precision.sql`?**  
To widen `grade_point` to `DECIMAL(4,2)` so the CBCS top grade (`O`) can store `10.00` without numeric overflow.

**19. Why use `BigDecimal` instead of `double` for attendance percentages and GPA?**  
Binary floating-point introduces rounding inaccuracies at grading/warning boundaries (e.g., `74.999999...` vs `75.00`). `BigDecimal` with explicit rounding scales guarantees deterministic academic results.

**20. How does bulk attendance prevent duplicate records for the same date?**  
The database enforces a unique index on `(student_id, course_id, attendance_date)`. In `AttendanceService.markBulk`, callers explicitly pass `overwriteExisting` to update existing rows safely or reject duplicates.

**21. How are SQL injection risks eliminated?**  
All 15 repositories use Spring Data JPA derived queries or parameterized JPQL `@Query` annotations—zero string concatenation or raw `nativeQuery` calls.

---

## Frontend Architecture & Testing

**22. Why proxy `/api` through Vite in dev and Nginx in Docker/prod?**  
Same-origin requests (`/api/v1`) eliminate cross-origin cookie complications with `HttpOnly`, `SameSite=Lax` refresh cookies and `XSRF-TOKEN` cookies.

**23. How do authenticated CSV and document downloads work when the JWT is in memory?**  
Plain `<a href>` links cannot attach `Authorization` headers. Instead, `operationsService.js` fetches with Axios (`responseType: 'blob'`), sanitizes the `Content-Disposition` filename safely, creates an object URL, triggers download, and revokes the URL.

**24. How did you handle React key collisions in low-attendance warning tables?**  
One student can have warnings across multiple courses, so `studentId` isn't unique. `DataTable` supports a function `keyField`, allowing composite keys (`${studentId}-${courseId}`).

**25. How is the printable academic transcript implemented without a heavy PDF server?**  
`StudentTranscriptPage` uses structured semantic tables paired with `@media print` CSS rules (`no-print` utility classes hiding sidebar/topbar/buttons), enabling crisp native browser print/Save-to-PDF with zero extra server compute.

**26. Why test the frontend with Vitest + `happy-dom` instead of `jsdom`?**  
Upgrading to `vitest@5.1.2` cleared 5 dev-dependency advisories (including critical `tinypool` issues). `jsdom@31` hit `ERR_REQUIRE_ESM` on Node `20.18.0`, whereas `happy-dom@21` executed all 17 tests cleanly with zero vulnerabilities.

---

## Docker, CI/CD & AWS Cloud

**27. Why run the backend container as a non-root user and use multi-stage Dockerfiles?**  
Multi-stage builds strip Maven/Node toolchains from runtime images (smaller footprint, fewer CVEs). Running as the `educloud` non-root user follows least-privilege container hardening.

**28. Why isn't MySQL port `3306` published to the host in `docker-compose.yml`?**  
Only the Nginx edge proxy publishes port `80`. Keeping MySQL strictly on the internal `educloud-net` bridge network prevents accidental exposure on local or cloud host interfaces.

**29. Why use an EC2 IAM Instance Profile instead of storing AWS keys in `.env`?**  
IAM Instance Profiles deliver short-lived, auto-rotated credentials via IMDS with least-privilege permissions scoped strictly to the private S3 bucket and CloudWatch log group—eliminating long-lived static secrets.

**30. How does your CI/CD workflow protect production deployments?**  
`ci.yml` gates merges with Gitleaks secret scanning, `mvn -B test`, `npm audit --audit-level=high`, Vitest, Vite build, Docker image builds, and `docker compose config --quiet`. The `deploy-production` job targets the GitHub `production` Environment, requiring manual approval before SSH deployment.
