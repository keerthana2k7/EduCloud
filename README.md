# EduCloud — Cloud-Based Student Management System

![Status](https://img.shields.io/badge/Status-Modules%201%E2%80%9310%20(Code%20Complete%20%C2%B7%20Cloud%20Pending)-blue)
![Java](https://img.shields.io/badge/Java-21%20target-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-18.3.1%20%2F%20Vite%206-61DAFB?logo=react&logoColor=0f1e3d)
![MySQL](https://img.shields.io/badge/MySQL-8.0%20%2F%20Flyway-4479A1?logo=mysql&logoColor=white)
![License](https://img.shields.io/badge/Purpose-Portfolio%20%2F%20Educational-slate)

**EduCloud** is a full-stack, role-based **Student Management System** engineered with **Java 21 (bytecode target), Spring Boot 3.5.16, Spring Security 6, MySQL 8 / Flyway, and a React 18 + Vite 6 + Tailwind CSS 3 frontend**.

It centralizes institutional operations—student/faculty directories, enrollments, attendance tracking, examinations, weighted CBCS grading, announcements, documents, dashboards, CSV reporting, and immutable security audit logs—across three roles: **Administrator**, **Faculty**, and **Student**.

> **Project Status:** **All 10 modules** are implemented in this repository (complete Spring Boot REST API, full React/Vite/Tailwind frontend, multi-stage Docker/Nginx/Compose stack, automated backend & frontend tests, security review, GitHub Actions CI/CD pipeline, Postman collection, and full architecture/API/AWS/learning/interview documentation). **Runtime-only steps pending external infrastructure:** starting Docker Desktop for live `docker compose up --build` & Testcontainers verification, wiring AWS SDK v2 into `S3StorageService`, and provisioning AWS resources (EC2, RDS, S3, CloudWatch). See [Implementation Status Matrix](#implementation-status-matrix) and [TASKS.md](TASKS.md).

---

## Verified Technology Stack

Exact versions verified from [`backend/pom.xml`](backend/pom.xml), [`frontend/package.json`](frontend/package.json), and [`frontend/package-lock.json`](frontend/package-lock.json):

| Layer | Technologies & Versions |
|-------|-------------------------|
| **Backend** | Java 21 target (`maven.compiler.release=21`), Spring Boot `3.5.16` (Web MVC, Data JPA, Security 6, Validation, Actuator), targeted BOM overrides (Tomcat `10.1.63`, Jackson BOM `2.22.4`, `commons-lang3` `3.18.0`, Log4j2 `2.25.6`) |
| **Auth & Security** | `jjwt` `0.13.0` (HMAC-SHA JWT access tokens), BCrypt (cost 10), SHA-256-hashed rotating refresh tokens in `HttpOnly` cookies, double-submit CSRF (`X-XSRF-TOKEN`), sliding-window login rate limiter |
| **Database** | MySQL 8.0 (`mysql-connector-j`), Flyway (`V1`–`V3` production migrations; `V99` dev-only seed data excluded from `prod`) |
| **API Docs** | `springdoc-openapi-starter-webmvc-ui` `2.8.17` (Swagger UI disabled by default in `prod`) |
| **File Storage** | `StorageService` strategy — `LocalStorageService` (default local dev; UUID keys, extension/MIME allowlist, magic-byte validation, path-traversal guard) & `S3StorageService` (AWS SDK v2 `2.33.2`, `DefaultCredentialsProvider` / IAM role, SSE-AES256, presigned attachment URLs; unit-tested with mocks) |
| **Frontend** | React `18.3.1`, Vite `6.4.6` (`^6.0.5`), Tailwind CSS `3.4.19` (`^3.4.17`), React Router `7.18.8`, Axios `1.23.0` (`^1.7.9`), Recharts `2.15.4` (`^2.15.0`), Lucide React `0.469.0` |
| **Testing** | JUnit 5, Spring Boot Test, Spring Security Test, MockMvc, H2 in-memory DB (MySQL compatibility mode, test scope only) |
| **Security Tooling** | `.gitleaks.toml` + local pre-commit hook (`scripts/`), `.github/workflows/ci.yml` (push/PR: Gitleaks, tests, audit, Docker verify, gated deploy) & `.github/workflows/security-scan.yml` (weekly report-only OWASP Dependency-Check) |

---

## Implementation Status Matrix

| Capability | Status | Notes |
|------------|--------|-------|
| MySQL 8 schema & Flyway migrations (`V1`–`V3`) | **Implemented** | 16 normalized tables; `V99` fictional seed lives in `db/dev` and is excluded from `prod` |
| Auth, JWT, rotating refresh tokens, CSRF & rate limiting | **Implemented** | In-memory access token on frontend; `HttpOnly` cookie refresh with reuse detection |
| Academic APIs (departments, students, faculty, courses) | **Implemented** | Paginated search/filter/sort, RBAC, IDOR ownership guards, soft deactivation |
| Academic operations (enrollments, attendance, exams, marks) | **Implemented** | Bulk marking, `< 75%` warnings, `BigDecimal` 10-point CBCS grading & SGPA/CGPA |
| Announcements, documents (local disk), dashboards, CSV & audit logs | **Implemented** | Magic-byte upload validation, attachment downloads, formula-safe RFC-4180 CSV exports |
| Frontend foundation, auth flow, public pages & role dashboards | **Implemented** | Landing, Login, 403/404, light/dark mode, collapsible sidebar, Admin/Faculty/Student dashboards with Recharts |
| Cloud file storage (`S3StorageService`) | **Implemented (Unit-Tested)** | AWS SDK v2 `2.33.2` (`S3Client` + `S3Presigner`, `DefaultCredentialsProvider`, SSE-AES256, presigned attachment URLs); unit-tested via `S3StorageServiceTest`; live AWS bucket test pending provisioning |
| Frontend operational CRUD & detail pages | **Implemented** | All Admin (12), Faculty (9), and Student (8) pages wired to live APIs, including bulk attendance/marks, CSV downloads, documents & printable transcript |
| Automated security workflow (`.github/workflows/security-scan.yml`) | **Implemented (Not Yet Executed on GitHub)** | Deduplicated to weekly/manual report-only OWASP Dependency-Check; Gitleaks & tests live in `.github/workflows/ci.yml` |
| Docker, Nginx & `docker-compose.yml` (Module 8) | **Partially Implemented** | Multi-stage `Dockerfile`s, `nginx/nginx.conf`, and `docker-compose.yml` added & syntax-validated (`docker compose config --quiet`); live `docker compose up --build` verification pending Docker Desktop |
| Expanded QA — Testcontainers & Vitest (Module 9) | **Partially Implemented** | Backend (`33` passed, `3` Testcontainers skipped without Docker), frontend Vitest (`17/17`), working-tree + history Gitleaks scans, and [`docs/TESTING.md`](docs/TESTING.md) verified |
| CI/CD Pipeline & Documentation (Module 10) | **Implemented (Locally Validated)** | `.github/workflows/ci.yml` (secret scan, backend/frontend CI, Docker verify, manual-approval deploy — not yet executed on GitHub), Postman collection, and full `docs/` suite |
| Live AWS Deployment (EC2, RDS, S3, CloudWatch) | **Planned / Pending** | Blueprint documented in [`docs/AWS_DEPLOYMENT.md`](docs/AWS_DEPLOYMENT.md); no cloud resources provisioned |

---

## Architecture

### Current Implemented Architecture (Local Development)

```mermaid
flowchart LR
    Browser["Browser (React 18 + Tailwind CSS)"] -->|"Same-origin HTTP"| Vite["Vite 6 Dev Server (:5173)\n/api proxy"]
    Vite -->|"/api/v1/* (Bearer JWT + Cookies)"| API["Spring Boot 3.5.16 REST API (:8080)\n14 Controllers · Spring Security 6"]
    API -->|"Spring Data JPA + Flyway"| DB[("MySQL 8.0")]
    API -->|"LocalStorageService"| FS[("Local Disk\n./uploads")]
```

### Proposed AWS Cloud Architecture (Pending — Module 10)

> The diagram below represents the **target deployment design only**. Docker, Nginx, EC2, RDS, private S3, CloudWatch, and deployment CI/CD are **not yet implemented or provisioned**.

```mermaid
flowchart TB
    Users["Users (HTTPS 443)"] --> Nginx["Nginx Reverse Proxy & TLS\n(Planned — Module 8/10)"]

    subgraph EC2["AWS EC2 — Single Instance (Planned)"]
        Nginx --> SPA["React Static Bundle"]
        Nginx --> API["Spring Boot API\n(IAM Instance Profile)"]
    end

    API -->|"MySQL 3306 (Private SG)"| RDS[("AWS RDS MySQL 8\n(Planned, Not Public)")]
    API -->|"AWS SDK v2 Presigned URLs"| S3[("AWS S3 Private Bucket\n(Planned, Block Public Access)")]
    API -->|"Logs Driver / Agent"| CW["AWS CloudWatch Logs\n(Planned)"]
    GHA["GitHub Actions Deploy\n(Planned — Manual Approval)"] -->|"SSH / Compose Deploy"| EC2
```

For design rationale, ER diagrams, ADRs, and CBCS grading policy, see [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) and [`docs/DATABASE_DESIGN.md`](docs/DATABASE_DESIGN.md).

---

## Directory Structure

```text
EduCloud/
├── .github/workflows/
│   └── security-scan.yml             # Gitleaks, backend tests & report-only OWASP check
├── backend/
│   ├── pom.xml                       # Spring Boot 3.5.16, Java 21 release target
│   ├── .mvn/wrapper/maven-wrapper.properties
│   └── src/
│       ├── main/java/com/educloud/
│       │   ├── audit/                # AuditLogService
│       │   ├── config/               # SecurityConfig, OpenApiConfig, EduCloudProperties, DevAccountPasswordInitializer
│       │   ├── controller/           # 14 REST controllers (/api/v1/*)
│       │   ├── dto/                  # Request/response Java records
│       │   ├── entity/               # 15 JPA entities + 10 enums
│       │   ├── exception/            # Domain exceptions & GlobalExceptionHandler
│       │   ├── mapper/               # Entity-to-DTO mappers
│       │   ├── repository/           # 15 Spring Data JPA repositories
│       │   ├── security/             # JWT, cookie helper, rate limiter, AccessControlService
│       │   ├── service/              # 15 domain, grading, analytics & report services
│       │   ├── storage/              # StorageService (LocalStorageService + S3 stub)
│       │   └── util/                 # ClientIpUtil, CsvUtil, PaginationUtil, TokenHashUtil
│       ├── main/resources/
│       │   ├── application.yml       # Shared config (no default active profile)
│       │   ├── application-dev.yml   # Dev profile (mandatory env vars; loads db/dev)
│       │   ├── application-prod.yml  # Prod profile (excludes db/dev; Swagger off)
│       │   └── db/
│       │       ├── migration/        # V1__init_schema, V2__seed_roles, V3__widen_grade_point_precision
│       │       └── dev/              # V99__seed_dev_data.sql (dev-only fictional dataset)
│       └── test/
│           ├── java/com/educloud/    # 10 test classes (36 JUnit 5 @Test methods: 33 run + 3 Docker-gated Testcontainers)
│           └── resources/application-test.yml
├── frontend/
│   ├── .dockerignore                 # Excludes node_modules, dist, .env
│   ├── .env.example                  # VITE_API_BASE_URL=/api/v1 (Vite proxy default)
│   ├── Dockerfile                    # Multi-stage Node 20 build -> Nginx static server
│   ├── nginx-spa.conf                # Internal SPA routing & asset caching
│   ├── index.html                    # Entry HTML with flash-free dark-mode init
│   ├── package.json                  # React 18, Vite 6, Tailwind 3, Router 7, Axios, Recharts
│   ├── vite.config.js                # /api -> http://localhost:8080 dev proxy & chunk splitting
│   ├── tailwind.config.js            # Navy/Indigo theme tokens & class-based dark mode
│   └── src/
│       ├── components/               # UI primitives, ChangePasswordModal, AnnouncementsPanel
│       ├── context/                  # AuthContext, ThemeContext, ToastContext
│       ├── layouts/                  # AuthLayout, DashboardLayout (collapsible sidebar + breadcrumbs)
│       ├── pages/                    # public/, admin/, faculty/, student/, shared/
│       ├── routes/                   # ProtectedRoute & PublicOnlyRoute guards
│       ├── services/                 # api.js (in-memory JWT + single-flight refresh) & API modules
│       ├── styles/                   # Tailwind entry & CSS custom properties
│       └── utils/                    # Formatting, role mapping & sidebar navigation config
├── docs/                             # ARCHITECTURE.md, DATABASE_DESIGN.md
├── nginx/
│   └── nginx.conf                    # Edge reverse proxy (/api -> backend, / -> frontend)
├── scripts/                          # install-hooks.ps1, install-hooks.sh, hooks/pre-commit
├── docker-compose.yml                # MySQL 8, backend, frontend & Nginx (health-checked)
├── .env.example                      # Safe root environment template
├── .gitignore                        # Secret, upload, build & node_modules exclusions
├── .gitleaks.toml                    # Local secret-scanning configuration
├── SECURITY.md                       # Security policy & responsible disclosure
└── TASKS.md                          # 10-module roadmap tracker
```

---

## Core API Endpoint Groups

When running in `dev` (or with `SWAGGER_ENABLED=true`):
- **Swagger UI:** `http://localhost:8080/swagger-ui.html`
- **OpenAPI Spec:** `http://localhost:8080/v3/api-docs`
- **Health Check:** `http://localhost:8080/actuator/health`

| Prefix | Responsibility |
|--------|----------------|
| `/api/v1/auth/*` | CSRF cookie, login, rotating refresh, logout, `/me`, change-password |
| `/api/v1/departments` | Department CRUD & soft deactivation |
| `/api/v1/students` | Paginated directory, self-profile (`/me`), ownership-protected reads |
| `/api/v1/faculty` | Paginated directory, profiles, course assignments |
| `/api/v1/courses` | Course catalog CRUD with enrollment count & assigned faculty |
| `/api/v1/enrollments` | Duplicate-safe course enrollments & status transitions |
| `/api/v1/attendance` | Single/bulk marking, summaries, `< 75%` warnings |
| `/api/v1/examinations` & `/api/v1/marks` | Assessments, server-side CBCS grading, SGPA/CGPA transcripts |
| `/api/v1/announcements` | Role-, department-, and course-scoped notices |
| `/api/v1/documents` | Validated upload/download/delete (magic-byte + MIME/extension checks; local disk in dev) |
| `/api/v1/dashboard/*` | Admin, Faculty & Student dashboard KPIs and chart datasets |
| `/api/v1/reports/*` | Analytics & formula-safe CSV exports |
| `/api/v1/audit-logs` | Admin-only paginated audit trail |

---

## Local Setup & Execution

### Prerequisites
- **Java 21+** (bytecode targets Java 21; compatible with JDK 21–25)
- **Maven 3.9+**
- **MySQL 8.0**
- **Node.js 20+** and **npm 10+**

### 1. Clone the Repository

```powershell
git clone https://github.com/keerthana2k7/EduCloud.git
cd EduCloud
```

### 2. Create a Least-Privilege MySQL Database

```sql
CREATE DATABASE educloud CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'educloud_user'@'localhost' IDENTIFIED BY '<strong_password>';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES
  ON educloud.* TO 'educloud_user'@'localhost';
FLUSH PRIVILEGES;
```

Flyway runs `V1`–`V3` automatically on startup; under `dev`, it also loads `db/dev/V99__seed_dev_data.sql` (seeded accounts remain locked unless unlocked by `DEV_*_PASSWORD` environment variables via `DevAccountPasswordInitializer`).

### 3. Generate a Cryptographically Secure `JWT_SECRET`

Never reuse sample or committed keys. Generate a fresh 256-bit (32-byte) Base64 key:

**Windows PowerShell (5.1 and 7+):**
```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
[Convert]::ToBase64String($bytes)
```

**macOS / Linux / Git Bash:**
```bash
openssl rand -base64 32
```

### 4. Configure Environment Variables & Run the Backend

> **Important:** Spring Boot does **not** automatically read `.env` files. Variables must be set in your shell/process environment before launching Maven (missing `DB_USERNAME`, `DB_PASSWORD`, or `JWT_SECRET` causes startup to fail safely). `application.yml` intentionally sets **no default active profile**.

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
$env:DB_URL = "jdbc:mysql://localhost:3306/educloud?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME = "<your_mysql_user>"
$env:DB_PASSWORD = "<your_strong_mysql_password>"
$env:JWT_SECRET = "<your_generated_base64_secret>"
# Optional: unlock seeded dev accounts (minimum 8 chars; accounts stay locked if unset)
$env:DEV_ADMIN_PASSWORD = "<your_local_dev_admin_password>"
$env:DEV_FACULTY_PASSWORD = "<your_local_dev_faculty_password>"
$env:DEV_STUDENT_PASSWORD = "<your_local_dev_student_password>"

cd backend
mvn spring-boot:run
```

> **Note:** On macOS/Linux, substitute `export VAR=value`. Keep `.env` untracked if you store local copies from `.env.example`.

### 5. Install, Configure & Run the Frontend

```powershell
cd frontend
npm install
# Optional: copy frontend/.env.example to frontend/.env.local if overriding proxy target
# Copy-Item .env.example .env.local
npm run dev
```

- Open `http://localhost:5173`.
- **Proxy Configuration:** `frontend/.env.example` defaults to `VITE_API_BASE_URL=/api/v1` so Vite proxies `/api` requests to `VITE_DEV_PROXY_TARGET` (`http://localhost:8080`). Keeping requests same-origin ensures `HttpOnly` refresh cookies and `XSRF-TOKEN` cookies work cleanly without cross-origin cookie issues. *(If overriding with the full backend URL as shown in the root `.env.example`, ensure `CORS_ALLOWED_ORIGINS` matches your frontend origin.)*
- **Production Build:** `npm run build` outputs the static bundle to `frontend/dist/` (preview locally with `npm run preview`).

### 6. Run the Full Stack with Docker Compose *(requires Docker Desktop)*

Copy `.env.example` to `.env`, replace `MYSQL_ROOT_PASSWORD`, `DB_PASSWORD`, `JWT_SECRET` (and optionally `DEV_*_PASSWORD`), then run:

```powershell
docker compose up --build
```

- **App (via Nginx):** `http://localhost` *(override with `APP_HTTP_PORT`, e.g., `8088`)*
- **Health Checks:** `http://localhost/nginx-health` and `http://localhost/actuator/health`
- **Database Isolation:** MySQL 8.0 stays strictly inside the `educloud-net` bridge network (not published to host port `3306` by default) with persistent volumes `mysql_data` and `backend_uploads`.
- **Stop (keeping data):** `docker compose down`

---

## Testing & Verification

### Backend Automated Tests
Runs against an isolated H2 in-memory database in MySQL compatibility mode (no local MySQL required):

```powershell
cd backend
mvn test
```

The test suite contains **36 JUnit 5 `@Test` methods** across 10 classes (**33 passed, 3 Testcontainers skipped** when Docker is unavailable):

| Test Class | Tests | Focus |
|------------|:-----:|-------|
| `SecurityHardeningTest` | 6 | Proxy IP trust, rate-limit eviction, magic-byte validation, headers |
| `AuthSecurityIntegrationTest` | 5 | Login, refresh rotation, reuse detection, CSRF, logout |
| `AcademicManagementIntegrationTest` | 4 | Department, student, faculty & course RBAC/IDOR/validation |
| `EduCloudRepositoryTest` | 4 | JPA mappings, constraints & aggregations |
| `S3StorageServiceTest` | 4 | AWS SDK v2 S3 upload/download/delete/presigned URLs & guards (Mockito) |
| `AcademicOperationsIntegrationTest` | 3 | Enrollment, attendance, exams, marks & reports |
| `JwtTokenProviderTest` | 3 | Token signing, parsing & expiration |
| `GradeCalculationServiceTest` | 3 | 10-point CBCS grading & weighted GPA/CGPA |
| `MySqlTestcontainersIntegrationTest` | 3 *(skipped w/o Docker)* | Real MySQL 8 Flyway (`V1`–`V3`), `DECIMAL(4,2)` precision & auth |
| `LoginRateLimiterTest` | 1 | Sliding-window throttling |

> **JDK 25 Note:** Passing `-DargLine="-javaagent:<path-to-mockito-core-jar>"` avoids Mockito dynamic self-attach warnings/stalls on JDK 25.

### Frontend Checks
- `cd frontend && npm test` — runs Vitest + React Testing Library (**5 files / 17 tests passed**).
- `cd frontend && npm run build` — compiles and bundles the SPA via Vite (`dist/`).
- `cd frontend && npm audit` — reports **`0 vulnerabilities`**.
- Full verification details and security review checklist are recorded in [`docs/TESTING.md`](docs/TESTING.md).

---

## Security Practices

- **No committed secrets:** Credentials, keys, and `JWT_SECRET` are injected strictly via environment variables; `.gitignore` blocks `.env`, keys, and local uploads.
- **Session defense:** Access tokens live in JS memory only (`src/services/api.js`); refresh tokens are SHA-256-hashed in MySQL, rotated on every use with reuse detection, and sent in `HttpOnly`, `SameSite=Lax` cookies protected by double-submit CSRF.
- **Hardened HTTP & uploads:** Security headers (`X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy`, `Permissions-Policy`, `HSTS`), upload extension/MIME/magic-byte verification, UUID storage keys, and `Content-Disposition: attachment` downloads.
- **Local pre-commit hook:** Install the Gitleaks pre-commit hook locally:
  ```powershell
  .\scripts\install-hooks.ps1
  ```
- **CI security scan:** [`.github/workflows/security-scan.yml`](.github/workflows/security-scan.yml) runs Gitleaks, `mvn -B test`, and a report-only OWASP Dependency-Check (`continue-on-error: true`). Deployment CI/CD is pending for Module 10.
- See [`SECURITY.md`](SECURITY.md) for responsible disclosure guidelines.

---

## Documentation & Tooling

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — System design, diagrams & ADRs
- [`docs/DATABASE_DESIGN.md`](docs/DATABASE_DESIGN.md) — 16-table ER design & CBCS grading policy
- [`docs/API_DOCUMENTATION.md`](docs/API_DOCUMENTATION.md) — Full REST endpoint reference across 14 controllers
- [`docs/TESTING.md`](docs/TESTING.md) — Verified backend (`29/29`), frontend (`17/17`), Gitleaks & security review report
- [`docs/AWS_DEPLOYMENT.md`](docs/AWS_DEPLOYMENT.md) — Step-by-step AWS EC2/RDS/S3/CloudWatch blueprint, costs & cleanup
- [`docs/LEARNING_GUIDE.md`](docs/LEARNING_GUIDE.md) — End-to-end architecture walkthrough & recommended reading order
- [`docs/INTERVIEW_PREPARATION.md`](docs/INTERVIEW_PREPARATION.md) — 30 project-based Q&As
- [`postman/EduCloud.postman_collection.json`](postman/EduCloud.postman_collection.json) — Ready-to-import Postman collection (placeholder variables only)

## Pending Runtime & Cloud Steps

- **Docker & Testcontainers:** Start Docker Desktop, populate `.env`, run `docker compose up --build`, and add Testcontainers MySQL 8 tests.
- **AWS Cloud Provisioning:** Provision private S3 bucket, RDS MySQL 8, EC2 with IAM Instance Profile, CloudWatch Logs & HTTPS per [`docs/AWS_DEPLOYMENT.md`](docs/AWS_DEPLOYMENT.md), then configure GitHub `production` environment secrets for `.github/workflows/ci.yml`.
