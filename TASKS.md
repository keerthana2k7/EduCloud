# EduCloud — Development Tasks & Daily Module Tracker

EduCloud is being built and pushed to GitHub **one module per day** across 10 structured phases.

Legend: `[x]` Completed & verified · `[~]` In Progress · `[ ]` Pending · `[!]` Blocked

---

## Module Delivery Log

| Day | Module / Phase | Branch / Commit Scope | Status | Date |
|-----|----------------|-----------------------|--------|------|
| Day 1 | **Phase 1:** Requirements, Architecture, DB Design & Flyway Schema | `main` (`feat(phase-1): ...`) | Completed | 2026-12-21 |
| Day 2 | **Phase 2:** Spring Boot Setup, Maven, Entities & Repositories | `main` (`feat(module-2): ...`) | Completed | 2026-12-22 |
| Day 3 | **Phase 3:** Authentication, JWT Security, Refresh Rotation & RBAC | `main` (`feat(module-3): ...`) | Completed | 2026-12-23 |
| Day 4 | **Phase 4:** Student, Faculty, Department & Course Management APIs | `main` (`feat(module-4): ...`) | Completed | 2026-12-24 |
| Day 5 | **Phase 5:** Enrollment, Attendance, Exams, Marks, Announcements, Documents & Reports | `main` (`feat(module-5): ...`) | Completed | 2026-12-26 |
| Day 6 | **Phase 6:** React + Vite + Tailwind Frontend Setup, Auth & Dashboards | `main` (`feat(module-6): ...`) | Completed | 2026-12-26 |
| Day 7 | **Phase 7:** Complete Frontend–Backend Integration (All Role Pages) | `main` (`feat(module-7): ...`) | Completed | 2026-12-27 |
| Day 8 | **Phase 8:** Docker, Docker Compose, Nginx & Local Verification | `main` | In Progress (configs validated; live build pending Docker Desktop) | 2026-12-28 |
| Day 9 | **Phase 9:** Automated Testing (JUnit/Mockito/Vitest), Security Checks & Bug Fixes | `main` | Completed (Testcontainers pending Docker Desktop) | 2026-12-30 |
| Day 10 | **Phase 10:** AWS Deployment Prep, CI/CD, Postman & Final Documentation | `main` | Completed (live AWS deploy pending account setup) | 2026-12-30 |

---

## Detailed Checklist

### Phase 1 — Requirements, Architecture & Database Design (Day 1)
- [x] Inspect workspace and installed toolchains (Java 25 targeting Java 21, Node 24, npm 11, Docker 29, Maven 3.9.8 cached)
- [x] Initialize isolated Git repository connected to `https://github.com/keerthana2k7/EduCloud.git`
- [x] Create `.gitignore` and `.env.example` (zero secrets committed)
- [x] Document system architecture, diagrams, ADRs & security blueprint (`docs/ARCHITECTURE.md`)
- [x] Document normalized 16-table database design, ER diagram, indexes & grading rules (`docs/DATABASE_DESIGN.md`)
- [x] Create production Flyway migration (`backend/src/main/resources/db/migration/V1__init_schema.sql`)
- [x] Create core role reference migration (`backend/src/main/resources/db/migration/V2__seed_roles.sql`)
- [x] Write professional initial `README.md` with diagrams, roadmap & PowerShell setup notes
- [x] Verify SQL syntax/structure and push Module 1 to GitHub

### Phase 2 — Spring Boot Setup, Migrations & Entities (Day 2)
- [x] Create `backend/pom.xml` (Spring Boot 3.5.5, Java 21 target, JPA, Security, Actuator, Flyway, MySQL, Validation, OpenAPI, H2 tests)
- [x] Configure Maven wrapper properties (`.mvn/wrapper/maven-wrapper.properties`)
- [x] Create `application.yml`, `application-dev.yml`, `application-prod.yml`, and `application-test.yml`
- [x] Create `EduCloudApplication.java` under `com.educloud`
- [x] Implement 10 domain enums and 15 JPA entities mapping all 16 MySQL tables (`user_roles` via `@JoinTable`)
- [x] Implement 15 Spring Data JPA repositories with paginated search `countQuery`s, ownership checks, and aggregations
- [x] Create dev-only seed data migration (`db/dev/V99__seed_dev_data.sql`: 5 depts, 10 faculty, 50 students, 15 courses, 150 enrollments, 400 attendance, 30 exams, 200 marks, 6 announcements, 3 dev accounts with real BCrypt hashes)
- [x] Verify Maven compilation (`release 21`) and JPA repository tests (`4/4` passed on H2 MySQL mode)

### Phase 3 — Authentication, Authorization & Security (Day 3)
- [x] Spring Security 6 filter chain (stateless Bearer JWT access + HttpOnly refresh cookie + security headers)
- [x] BCrypt password hashing & HMAC-SHA JWT token provider (`jjwt` 0.12.6)
- [x] Refresh token rotation & reuse detection stored as SHA-256 hashes in `refresh_tokens`
- [x] Double-submit cookie CSRF protection on cookie-authenticated endpoints (`POST /refresh`, `POST /logout`)
- [x] Sliding-window login rate limiter (`429 Too Many Requests`)
- [x] Restricted CORS configuration from environment variables
- [x] `/api/v1/auth/login`, `/refresh`, `/logout`, `/change-password`, `/me`, `/csrf`
- [x] Global exception handler (`@RestControllerAdvice`) & safe `ApiErrorResponse` payload
- [x] Audit logging service (`audit_logs`) & OpenAPI Bearer JWT scheme
- [x] Full unit & MockMvc security integration tests (`12/12` passing)

### Phase 4 — Student, Faculty, Department & Course Management (Day 4)
- [x] Department CRUD APIs (`/api/v1/departments`)
- [x] Student CRUD APIs with search, filter, sort, pagination, soft deactivate (`/api/v1/students`)
- [x] Faculty CRUD & course assignment APIs (`/api/v1/faculty`)
- [x] Course CRUD APIs (`/api/v1/courses`)
- [x] DTOs, mappers, validation annotations & resource-ownership security checks
- [x] OpenAPI/Swagger annotations
- [x] MockMvc integration tests covering RBAC, IDOR ownership, validation, conflicts, and pagination (`16/16` passing)

### Phase 5 — Attendance, Exams, Enrollment, Announcements, Documents & Reports (Day 5)
- [x] Enrollment APIs with duplicate prevention (`/api/v1/enrollments`)
- [x] Bulk & single attendance marking, percentage calculation, `< 75%` warnings (`/api/v1/attendance`)
- [x] Examination & marks APIs, grade calculation, GPA/CGPA service (`/api/v1/examinations`, `/api/v1/marks`)
- [x] Role-scoped announcements (`/api/v1/announcements`)
- [x] Storage abstraction (local dev + private AWS S3 prod adapter stub) (`/api/v1/documents`)
- [x] Dashboard KPI & chart endpoints (admin, faculty, student) (`/api/v1/dashboard/*`)
- [x] Analytics & CSV report export with formula-injection neutralization (`/api/v1/reports`)
- [x] Audit log read endpoint (`/api/v1/audit-logs`)
- [x] Flyway `V3__widen_grade_point_precision.sql` (`DECIMAL(4,2)` for `10.00` `'O'` grade)
- [x] Unit & MockMvc integration tests (`22/22` passing)

### Phase 6 — React Frontend & Responsive Dashboards (Day 6)
- [x] Initialize React + Vite + Tailwind CSS + React Router + Axios + Recharts + Lucide Icons
- [x] Design system: Navy/Indigo palette, light & dark mode, typography, skeletons, empty/error states, toasts, modals
- [x] AuthContext, protected routes, Axios interceptors with silent refresh
- [x] Public pages: Landing, Login, 403 Unauthorized, 404 Not Found
- [x] Collapsible sidebar + topbar dashboard layout with breadcrumbs
- [x] Role-based dashboards (Admin, Faculty, Student) connected to `/api/v1/dashboard/*` & `/api/v1/announcements` with Recharts visualizations

### Phase 7 — Complete Frontend–Backend Integration (Day 7)
- [x] All Administrator pages (dashboard, students, faculty, departments, courses, enrollments, attendance, exams, announcements, reports, audit logs, settings)
- [x] All Faculty pages (dashboard, assigned courses, student list, mark attendance, attendance history, enter marks, performance reports, announcements, profile)
- [x] All Student pages (dashboard, profile, courses, attendance, results, performance charts, announcements, printable/downloadable reports)
- [x] CSV download & printable academic transcript view

### Phase 8 — Docker, Nginx & Local Verification (Day 8)
- [x] Backend multi-stage `Dockerfile` & `.dockerignore`
- [x] Frontend multi-stage `Dockerfile`, `nginx-spa.conf` & `.dockerignore`
- [x] Nginx reverse proxy config (`nginx/nginx.conf`)
- [x] `docker-compose.yml` with MySQL 8, persistent volumes, internal network & health checks (`docker compose config --quiet` valid)
- [ ] End-to-end verification via `docker compose up --build` *(pending Docker Desktop daemon startup)*

### Phase 9 — Automated Testing, Security Checks & Bug Fixing (Day 9)
- [x] Backend unit & integration tests verified on H2 MySQL mode + `S3StorageServiceTest` Mockito suite (Testcontainers `MySqlTestcontainersIntegrationTest` added with `disabledWithoutDocker = true`; runtime pending Docker Desktop)
- [x] Frontend tests (Vitest `5.1.2` + `happy-dom` + React Testing Library — `5` files / `17` tests passed, `0` npm audit vulnerabilities)
- [x] Security review (IDOR, RBAC, upload validation, CSRF, XSS, SQLi, working-tree + full-history Gitleaks secret scan)
- [x] Fix discovered defects (`DataTable` composite `keyField`, safe `Content-Disposition` filename decoding) and record real test outputs in `docs/TESTING.md`

### Phase 10 — AWS Deployment Prep, CI/CD & Documentation (Day 10)
- [x] GitHub Actions CI/CD workflow (`.github/workflows/ci.yml` + manual-approval `production` deploy job)
- [x] Postman collection (`postman/EduCloud.postman_collection.json`)
- [x] `docs/API_DOCUMENTATION.md`
- [x] `docs/AWS_DEPLOYMENT.md` (EC2, RDS, S3, CloudWatch, HTTPS, IAM, Security Groups, costs, budgets, cleanup)
- [x] `docs/TESTING.md`
- [x] `docs/LEARNING_GUIDE.md`
- [x] `docs/INTERVIEW_PREPARATION.md` (30 project-based Q&As)
- [x] Final `README.md` polish *(screenshots optional once live Docker/AWS stack is started)*
