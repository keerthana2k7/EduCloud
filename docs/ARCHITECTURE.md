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

*(Planned target deployment — no AWS resources are provisioned yet.)*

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
- **S3 bucket is 100% private** — all student documents and profile pictures are accessed only after backend authorization via short-lived presigned URLs (configurable `1–60` min; default `15` min in `prod`, `10` min in `.env.example`).
- **Least-privilege IAM Instance Profile** attached to EC2 — avoids storing static `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` on disk.

---

## 4. Backend Layered Architecture

All backend source code lives under `backend/src/main/java/com/educloud`:

```text
com.educloud
├── audit          # Audit log service capturing WHO did WHAT, WHEN, and on WHICH resource
├── config         # Spring Security, CORS, OpenAPI/Swagger, EduCloudProperties, DevAccountPasswordInitializer
├── controller     # 14 thin REST controllers (/api/v1/*) — HTTP mapping & validation triggers
├── dto            # Request/response Java records with Bean Validation annotations
├── entity         # 15 JPA entities + 10 domain enums mapped to 16 MySQL tables
├── exception      # Custom domain exceptions & @RestControllerAdvice global handler
├── mapper         # Pure entity <-> DTO mapping functions
├── repository     # 15 Spring Data JPA repositories & optimized queries
├── security       # JWT provider, auth filter, UserDetailsService, rate limiter, cookie helper, AccessControlService
├── service        # 15 business/domain services, @Transactional boundaries, authorization checks
├── storage        # StorageService strategy (LocalStorageService + AWS SDK v2 S3StorageService)
└── util           # ClientIpUtil, CsvUtil, PaginationUtil, TokenHashUtil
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
├── components/    # Reusable UI primitives (DataTable, Modal, Toast, Skeleton, Badge, etc.) & panels
├── context/       # AuthContext (in-memory token + user), ThemeContext (light/dark), ToastContext
├── layouts/       # DashboardLayout (collapsible sidebar + topbar + breadcrumbs), AuthLayout
├── pages/         # Route-level pages grouped by public / admin / faculty / student / shared
├── routes/        # ProtectedRoute & PublicOnlyRoute guards
├── services/      # Axios instance, single-flight refresh interceptors, and domain API modules
├── styles/        # Tailwind CSS entry, print rules & CSS custom properties
├── test/          # Vitest + happy-dom + React Testing Library test suite
└── utils/         # Formatters, role mapping, navigation config & safe blob download helpers
```

---

## 8. File Storage Strategy Pattern

```mermaid
flowchart LR
    C["DocumentController"] --> S["DocumentService (Validation + Authz)"]
    S --> I["<<interface>> StorageService"]
    I -->|"educloud.storage.type=local"| L["LocalStorageService"]
    I -->|"educloud.storage.type=s3"| S3["S3StorageService (AWS SDK v2)"]
```

Validation rules enforced before storing any file:
- Allowlisted MIME types and extensions (`.pdf`, `.png`, `.jpg`, `.jpeg`, `.webp`, `.txt`, `.doc`, `.docx`) plus **magic-byte signature verification**.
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
