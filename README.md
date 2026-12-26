# EduCloud — Cloud-Based Student Management System

![Status](https://img.shields.io/badge/Status-Module%205%20Complete%20(5%2F10)-indigo)
![Java](https://img.shields.io/badge/Java-21%20LTS-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-Vite%20%2B%20Tailwind-61DAFB?logo=react&logoColor=black)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![AWS](https://img.shields.io/badge/AWS-EC2%20%7C%20RDS%20%7C%20S3-FF9900?logo=amazonaws&logoColor=white)

A production-oriented, cloud-ready **Student Management System** built to demonstrate real-world full-stack engineering skills in **Java 21, Spring Boot, Spring Security (JWT + Refresh Rotation), React, MySQL 8, Flyway, Docker, and AWS**.

> **Development Progress:** Built and pushed incrementally (**one module per day**).  
> Currently completed: **Day 5 — Module 5: Complete Backend API (Enrollments, Attendance & `<75%` Warnings, Exams/Marks & CBCS GPA/CGPA, Announcements, Documents, Dashboards, CSV Reports & Audit Logs).**  
> Track daily progress in [TASKS.md](TASKS.md).

---

## Problem Statement

Educational institutions often rely on fragmented spreadsheets, paper attendance registers, and manual mark sheets. This leads to duplicate records, slow grade calculations, poor visibility into low-attendance students, and weak data security.

**EduCloud** replaces manual record management with a single centralized, role-based, database-backed web platform where administrators, faculty, and students interact with real-time academic data securely.

---

## Key Features

- **Role-Based Access Control (RBAC):** Dedicated dashboards and strict backend authorization for **Admin**, **Faculty**, and **Student** roles.
- **Authentication & Security:** Short-lived JWT access tokens, rotating HttpOnly refresh cookies, BCrypt password hashing, login rate limiting, CSRF protection for cookie endpoints, CORS allowlisting, and ownership enforcement (preventing IDOR).
- **Student & Faculty Management:** Unique registration/employee IDs, department mapping, search/filter/sort/pagination, profile pictures, and soft deactivation.
- **Course & Enrollment Management:** Credits, semesters, faculty-course assignments, and duplicate-safe student enrollments.
- **Attendance Tracking:** Single & bulk daily attendance (`PRESENT`, `ABSENT`, `LATE`), duplicate prevention, automatic attendance percentage calculation, monthly reports, and **< 75% low-attendance warnings**.
- **Examinations & Grading:** Internal assessments, assignments, and semester exams with validation, configurable grading rules, automatic **GPA/CGPA calculation**, and performance trend charts.
- **Announcements:** Institution-wide, department-scoped, and course-scoped announcements with priority levels.
- **Document Storage:** Validated uploads using local storage in development and **private AWS S3 buckets with presigned URLs** in production.
- **Reports & Auditability:** Dashboard KPIs, department distributions, CSV exports, printable academic transcripts, and immutable administrative `audit_logs`.

---

## Technology Stack

| Layer | Technologies |
|-------|-------------|
| **Backend** | Java 21 LTS, Spring Boot 3.x, Spring MVC, Spring Data JPA, Hibernate, Spring Security, JWT, Maven, Bean Validation, Springdoc OpenAPI (Swagger), JUnit 5, Mockito |
| **Frontend** | React.js (Vite), JavaScript, Tailwind CSS, React Router, Axios, Recharts, Lucide React |
| **Database** | MySQL 8.0, Flyway Migrations (InnoDB, `utf8mb4`, foreign keys, `CHECK` constraints, indexes) |
| **Cloud & DevOps** | Docker, Docker Compose, Nginx Reverse Proxy, GitHub Actions CI/CD, AWS EC2, AWS RDS (MySQL), AWS S3 (private bucket), AWS CloudWatch |

---

## System Architecture

```mermaid
flowchart LR
    U[Browser / Client] --> N[Nginx Reverse Proxy]
    N -->|Static SPA| FE[React + Vite Frontend]
    N -->|/api/v1/*| BE[Spring Boot Modular Monolith]
    BE -->|Spring Data JPA + Flyway| DB[(MySQL 8 / AWS RDS)]
    BE -->|Local Dev / Presigned URLs| S3[(Local Storage / Private AWS S3)]
    BE -->|Structured Logs| CW[AWS CloudWatch]
```

See the full architecture breakdown, sequence diagrams, and ADRs in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

---

## Database ER Diagram (16 Normalized Tables)

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned_to
    users ||--o{ refresh_tokens : owns
    users ||--o{ audit_logs : triggers
    users ||--o| students : profile
    users ||--o| faculty : profile
    users ||--o{ announcements : publishes
    users ||--o{ documents : uploads

    departments ||--o{ students : contains
    departments ||--o{ faculty : employs
    departments ||--o{ courses : offers
    departments ||--o{ announcements : targets

    faculty ||--o{ faculty_courses : assigned
    courses ||--o{ faculty_courses : taught_by

    students ||--o{ enrollments : enrolls
    courses ||--o{ enrollments : includes

    students ||--o{ attendance : recorded_for
    courses ||--o{ attendance : tracked_in
    faculty ||--o{ attendance : marked_by

    courses ||--o{ examinations : schedules
    examinations ||--o{ marks : grades
    students ||--o{ marks : scores
    courses ||--o{ announcements : scopes
    students ||--o{ documents : owns
```

See the complete column-level schema, constraints, indexes, and GPA/CGPA rules in [docs/DATABASE_DESIGN.md](docs/DATABASE_DESIGN.md).

---

## Project Structure

```text
EduCloud/
├── backend/
│   ├── .mvn/wrapper/maven-wrapper.properties
│   ├── pom.xml                                      # Spring Boot 3.5.5, Java 21 target
│   └── src/
│       ├── main/
│       │   ├── java/com/educloud/
│       │   │   ├── EduCloudApplication.java
│       │   │   ├── audit/                           # AuditLogService (security & admin events)
│       │   │   ├── config/                          # SecurityConfig, OpenApiConfig, EduCloudProperties
│       │   │   ├── controller/                      # 14 REST controllers (Auth, Academic, Ops, Dashboards, Reports, Audit)
│       │   │   ├── dto/                             # auth, common, academic, ops, dashboard & audit DTOs
│       │   │   ├── entity/                          # 15 JPA entities + 10 domain enums
│       │   │   ├── exception/                       # Custom exceptions & GlobalExceptionHandler
│       │   │   ├── mapper/                          # Department, Student, Faculty & Course DTO mappers
│       │   │   ├── repository/                      # 15 Spring Data JPA repositories
│       │   │   ├── security/                        # JWT, filter, cookies, rate limiter, CSRF, AccessControlService
│       │   │   ├── service/                         # Core domain, CBCS grading, analytics & CSV services
│       │   │   ├── storage/                         # StorageService (LocalStorageService + S3StorageService adapter)
│       │   │   └── util/                            # TokenHashUtil, ClientIpUtil, PaginationUtil, CsvUtil
│       │   └── resources/
│       │       ├── application.yml                  # Shared config (ddl-auto=validate)
│       │       ├── application-dev.yml              # Dev profile (enables db/dev seed data)
│       │       ├── application-prod.yml             # Prod profile (excludes db/dev)
│       │       └── db/
│       │           ├── migration/
│       │           │   ├── V1__init_schema.sql      # All 16 MySQL 8 tables, FKs, checks, indexes
│       │           │   ├── V2__seed_roles.sql       # Reference roles (ADMIN, FACULTY, STUDENT)
│       │           │   └── V3__widen_grade_point_precision.sql # DECIMAL(4,2) for 10.00 'O' grade
│       │           └── dev/
│       │               └── V99__seed_dev_data.sql   # Dev-only fictional data & 3 demo accounts
│       └── test/
│           ├── java/com/educloud/
│           │   ├── controller/                      # Management & Operations MockMvc integration tests
│           │   ├── repository/EduCloudRepositoryTest.java
│           │   ├── security/                        # JWT, rate limiter & Auth MockMvc tests
│           │   └── service/                         # GradeCalculationServiceTest
│           └── resources/application-test.yml       # H2 MySQL-mode test config
├── frontend/                                        # Planned: Day 6-7 (React + Vite + Tailwind)
├── docs/
│   ├── ARCHITECTURE.md                              # System design, flows, ADRs & security blueprint
│   └── DATABASE_DESIGN.md                           # ER diagram, data dictionary & grading rules
├── .env.example                                     # Environment variables template (no secrets)
├── .gitignore
├── TASKS.md                                         # 10-day module tracker
└── README.md
```

*(Additional folders — `backend/src/main/java/com/educloud/*`, `frontend/src/*`, `nginx/`, `.github/workflows/`, `postman/` — are added progressively as each daily module is delivered.)*

---

## Local Development Setup (Windows PowerShell)

### 1. Clone the Repository

```powershell
git clone https://github.com/keerthana2k7/EduCloud.git
cd EduCloud
```

### 2. Configure Environment Variables

```powershell
Copy-Item .env.example .env
# Edit .env and fill in strong local values for DB_PASSWORD and JWT_SECRET.
```

Generate a secure Base64 256-bit `JWT_SECRET` in PowerShell:

```powershell
[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))
```

### 3. Apply Database Schema (Preview — Module 1)

With MySQL 8 running locally (automatic via Flyway starting in Module 2):

```powershell
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS educloud CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
Get-Content backend/src/main/resources/db/migration/V1__init_schema.sql | mysql -u root -p educloud
Get-Content backend/src/main/resources/db/migration/V2__seed_roles.sql | mysql -u root -p educloud
```

### 4. Development Demo Credentials (`dev` Profile Only)

| Role | Email | Password |
|------|-------|----------|
| Administrator | `admin@educloud.dev` | `REDACTED_DEMO_CREDENTIAL` |
| Faculty | `faculty@educloud.dev` | `REDACTED_DEMO_CREDENTIAL` |
| Student | `student@educloud.dev` | `REDACTED_DEMO_CREDENTIAL` |

> **Security Note:** These accounts exist strictly in `db/dev/V99__seed_dev_data.sql`, which is excluded from `application-prod.yml`.

### 5. Run Backend Tests

```powershell
cd backend
mvn test
```

> **Note:** React + Vite + Tailwind frontend (`npm run dev`), Docker Compose (`docker compose up --build`), and AWS CI/CD docs will be added in Modules 6–10 respectively.

---

## Security Highlights

- Zero secrets, passwords, API keys, or JWT keys committed to Git (`.env` is gitignored).
- Demo seed accounts will live strictly under the `dev` profile — **never** enabled in `prod`.
- Strict MySQL 8 `CHECK`, `UNIQUE`, and `FOREIGN KEY` constraints enforce integrity even outside the app layer.
- Private S3 bucket access via short-lived presigned URLs only (no public student documents).

---

## Screenshots

*Screenshots of the working Landing Page, Admin Dashboard, Faculty Attendance Console, and Student Performance Portal will be added once the Frontend Integration module (Day 7) is complete.*

---

## Documentation Index

- [System Architecture](docs/ARCHITECTURE.md)
- [Database Design & Grading Policy](docs/DATABASE_DESIGN.md)
- [Task & Daily Module Tracker](TASKS.md)
- *Planned (Module 10):* `API_DOCUMENTATION.md`, `AWS_DEPLOYMENT.md`, `TESTING.md`, `LEARNING_GUIDE.md`, `INTERVIEW_PREPARATION.md`

---

## Future Enhancements

- Email notifications (AWS SES) for low-attendance alerts and grade releases.
- PDF academic transcript generation server-side.
- Timetable & class scheduling module.
- Multi-institution (multi-tenant) support.
- Prometheus/Grafana or enhanced CloudWatch custom business metrics.

---

## License

Built for educational and portfolio demonstration purposes.
