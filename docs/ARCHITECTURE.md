# EduCloud — System Architecture

This document describes the architecture, design decisions, layer responsibilities, security flows, and target AWS cloud topology for **EduCloud** (Cloud-Based Student Management System).

---

## 1. Architectural Style: Modular Monolith

EduCloud uses a **modular monolithic architecture** rather than microservices.

**Why this matters:**
- **Simpler operations & lower cost:** One Spring Boot deployable and one React SPA run smoothly on a single student-budget AWS EC2 instance.
- **Strong ACID transactions:** Enrolling students, marking bulk attendance, recording exam marks, and writing audit logs happen atomically inside one MySQL 8 database.
- **Clean boundaries:** Code is organized strictly by layer and domain (`controller -> service -> repository`), making it easy to read, test, and extract into services later if scale demands it.

---

## 2. High-Level System Context

```mermaid
flowchart TB
    Admin["Administrator (Browser)"]
    Faculty["Faculty (Browser)"]
    Student["Student (Browser)"]

    subgraph EduCloud["EduCloud Platform"]
        Proxy["Nginx Reverse Proxy"]
        SPA["React + Vite SPA"]
        API["Spring Boot REST API (/api/v1)"]
        DB[("MySQL 8 / AWS RDS")]
        Storage[("Local Disk (Dev) / Private AWS S3 (Prod)")]
        Logs["Structured JSON Logs / AWS CloudWatch"]
    end

    Admin --> Proxy
    Faculty --> Proxy
    Student --> Proxy

    Proxy -->|"/"| SPA
    Proxy -->|"/api/v1/*"| API
    API -->|"JDBC / JPA / Flyway"| DB
    API -->|"StorageService Strategy"| Storage
    API -->|"Log Shipping"| Logs
```

---

## 3. Target AWS Cloud Architecture

*(Prepared for deployment in Phase 10 — no paid AWS resources are provisioned automatically.)*

```mermaid
flowchart TB
    Users["Users (HTTPS 443)"] --> SG_Web["Security Group: Web (80/443)"]
    SG_Web --> EC2["AWS EC2 (t3.small / t2.micro + Docker Compose)"]

    subgraph EC2_Containers["Containers on EC2"]
        Nginx["Nginx (TLS Termination + Reverse Proxy)"]
        FE["Frontend Static Bundle"]
        BE["Spring Boot Backend (IAM Instance Profile)"]
        Nginx --> FE
        Nginx --> BE
    end

    EC2 -->|"MySQL 3306 (Private Subnet SG)"| RDS[("AWS RDS MySQL 8 (Single-AZ, Encrypted)")]
    BE -->|"AWS SDK v2 (Presigned URLs)"| S3[("AWS S3 Private Bucket (Block Public Access)")]
    BE -->|"CloudWatch Agent / Logs Driver"| CW["AWS CloudWatch Logs & Alarms"]
    AdminOps["GitHub Actions (Manual Approval)"] -->|"SSH / Docker Deploy"| EC2
```

**Security Principles on AWS:**
- **RDS is never publicly accessible** — security group allows port `3306` only from the EC2 security group.
- **S3 bucket is 100% private** — all student documents and profile pictures are accessed only after backend authorization via short-lived presigned URLs (10 min expiry).
- **Least-privilege IAM Instance Profile** attached to EC2 — avoids storing static `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` on disk.

---

## 4. Backend Layered Architecture

All backend source code lives under `backend/src/main/java/com/educloud`:

```text
com.educloud
├── config         # Spring Security, CORS, OpenAPI/Swagger, S3/Storage, Async & Auditing config
├── controller     # Thin REST controllers (/api/v1/*) — HTTP mapping & validation triggers
├── service        # Business rules, @Transactional boundaries, authorization checks
├── repository     # Spring Data JPA repositories & optimized queries
├── entity         # JPA entity classes mapped to MySQL tables (never exposed in API responses)
├── dto            # Request/response Java records or POJOs with Bean Validation annotations
├── mapper         # Pure entity <-> DTO mapping functions
├── security       # JWT provider, auth filter, UserDetailsService, rate limiter, cookie helper
├── exception      # Custom domain exceptions & @RestControllerAdvice global handler
├── validation     # Custom Bean Validation annotations (e.g., valid academic year, file type)
├── audit          # Audit log service capturing WHO did WHAT, WHEN, and on WHICH resource
└── util           # Pagination helpers, CSV exporter, grading & GPA calculator utilities
```

### Request Lifecycle

```mermaid
sequenceDiagram
    participant C as React Client
    participant N as Nginx
    participant F as JwtAuthenticationFilter
    participant R as REST Controller
    participant S as Service (@Transactional)
    participant P as JPA Repository
    participant D as MySQL 8

    C->>N: HTTP Request + Bearer Access Token
    N->>F: Forward /api/v1/...
    F->>F: Validate JWT signature, expiry & claims
    F->>R: Set SecurityContext & invoke controller
    R->>R: Validate DTO (@Valid)
    R->>S: Call business method
    S->>S: Verify role + resource ownership
    S->>P: Query / persist entity
    P->>D: Parameterized SQL (prevents SQLi)
    D-->>P: Result rows
    P-->>S: Managed entity
    S->>S: Map Entity -> DTO & record audit log
    S-->>R: Response DTO
    R-->>C: Consistent JSON + HTTP Status
```

> **Beginner-Friendly Tip:** Never return `@Entity` objects directly from a controller. Returning **DTOs** prevents accidental password-hash leaks, avoids infinite JSON recursion on bidirectional JPA relationships, and lets you evolve your database schema without breaking frontend API contracts.

---

## 5. Authentication & Refresh Token Rotation Flow

EduCloud uses a **dual-token strategy** balancing usability and security:
1. **Access Token (JWT, 15 min TTL):** Sent in the `Authorization: Bearer <token>` header and kept in **JavaScript memory** (not `localStorage`) to minimize XSS impact.
2. **Refresh Token (Opaque random UUID/SHA-256 hash stored in `refresh_tokens`, 7 day TTL):** Sent in an **`HttpOnly`, `SameSite=Lax`, `Secure` (prod) cookie**, scoped to `/api/v1/auth`.
3. **Rotation & Reuse Detection:** Every `/api/v1/auth/refresh` call revokes the old token (`revoked_at` + `replaced_by_token_hash`) and issues a new pair. If a previously revoked token is replayed, the server immediately revokes all active tokens for that user.

```mermaid
sequenceDiagram
    participant U as User Browser
    participant A as AuthController
    participant DB as refresh_tokens Table

    U->>A: POST /api/v1/auth/login (email, password)
    A->>A: Check login rate limit & BCrypt hash
    A->>DB: Store SHA-256 hash of refresh token
    A-->>U: 200 OK {accessToken, user} + Set-Cookie: refresh_token (HttpOnly)

    Note over U,A: Later, access token expires (401)
    U->>A: POST /api/v1/auth/refresh (Cookie + CSRF token)
    A->>DB: Lookup & verify token is active and unexpired
    A->>DB: Revoke old token, insert new hashed token
    A-->>U: 200 OK {newAccessToken} + Set-Cookie: new refresh_token

    U->>A: POST /api/v1/auth/logout (Cookie + CSRF token)
    A->>DB: Mark refresh token revoked
    A-->>U: 204 No Content (Clear-Cookie)
```

---

## 6. Authorization Matrix (RBAC + Ownership)

| Resource / Action | ADMIN | FACULTY | STUDENT |
|-------------------|:-----:|:-------:|:-------:|
| Manage users, departments, courses, enrollments | Full | Read assigned | Read enrolled |
| Create/update/deactivate students & faculty | Full | Read assigned students | Read/update own limited profile |
| Mark/update attendance | Full | Only assigned courses | Read **own** only |
| Enter/update marks & schedule exams | Full | Only assigned courses | Read **own** only |
| Publish announcements | Institution / Dept / Course | Only assigned courses | Read visible only |
| Upload/view documents | All | Assigned course materials | Own profile pic & docs only |
| Dashboards & analytics | Admin global | Faculty courses | Student personal |
| Audit logs & CSV global exports | Full | Course-level reports | Download **own** transcript |

**IDOR Prevention:** Every `GET /students/{id}`, `GET /attendance/student/{id}`, `GET /marks/student/{id}`, and document download validates ownership in the service layer against the authenticated principal's `user_id` — URL tampering returns `403 Forbidden`.

---

## 7. Frontend Architecture

```text
frontend/src/
├── assets/        # Logos, illustrations, static media
├── components/    # Reusable UI primitives (Button, Card, Table, Modal, Toast, Skeleton, Badge)
├── layouts/       # DashboardLayout (collapsible sidebar + topbar + breadcrumbs), AuthLayout
├── pages/         # Route-level pages grouped by public / admin / faculty / student
├── features/      # Domain-specific widgets & forms (attendance grid, marks entry, charts)
├── services/      # Axios instance, interceptors, and API service modules per domain
├── hooks/         # Custom hooks (useAuth, useTheme, useDebounce, usePagination)
├── context/       # AuthContext (in-memory token + user) and ThemeContext (light/dark)
├── routes/        # Route definitions, ProtectedRoute, RoleGuard
├── utils/         # Formatters, GPA display helpers, CSV trigger, validation schemas
└── styles/        # Tailwind CSS entry & CSS custom properties for Navy/Indigo theme
```

---

## 8. File Storage Strategy Pattern

```mermaid
flowchart LR
    C["DocumentController"] --> S["DocumentService (Validation + Authz)"]
    S --> I["<<interface>> FileStorageService"]
    I -->|"@Profile('dev') / storage.type=local"| L["LocalFileStorageService"]
    I -->|"@Profile('prod') / storage.type=s3"| S3["S3FileStorageService"]
```

Validation rules enforced before storing any file:
- Allowlisted MIME types and extensions (`.jpg`, `.jpeg`, `.png`, `.webp` for avatars; `.pdf` for academic documents).
- Server-side filename randomization (`UUID` + sanitized extension) — original filename is stored only as metadata in MySQL to prevent path traversal.
- Maximum file size capped at **5 MB** (`STORAGE_MAX_FILE_SIZE_MB`).

---

## 9. Key Architecture Decision Records (ADRs)

| ID | Decision | Rationale |
|----|----------|-----------|
| ADR-01 | Modular Monolith over Microservices | Eliminates distributed transactions, network overhead, and extra AWS cost while preserving clean module separation. |
| ADR-02 | Flyway migrations with `ddl-auto=validate` | Guarantees versioned, reproducible schema changes; Hibernate validates entities without silently mutating production tables. |
| ADR-03 | Refresh token hashing (`SHA-256`) in MySQL | Even if the database is leaked, raw refresh tokens cannot be replayed by an attacker. |
| ADR-04 | Soft deactivation (`status = INACTIVE`) for students/faculty | Preserves historical attendance, enrollment, and marks integrity for transcripts and audits. |
| ADR-05 | Separate `db/migration` (prod) and `db/dev` (seed) | Prevents demo credentials or fictional student data from ever entering production databases. |
| ADR-06 | Java 21 LTS bytecode target | Ensures modern Java features (`record`, pattern matching, virtual-thread readiness) and broad cloud/Docker image support. |
