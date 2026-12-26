# EduCloud — Database Design & Data Dictionary

Database Engine: **MySQL 8.0+ (InnoDB)**  
Character Set / Collation: **`utf8mb4` / `utf8mb4_unicode_ci`**  
Migration Tool: **Flyway** (`backend/src/main/resources/db/migration/`)  
Hibernate Setting (runtime): **`spring.jpa.hibernate.ddl-auto=validate`**

---

## 1. Entity–Relationship Diagram (16 Tables)

```mermaid
erDiagram
    users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned_to
    users ||--o{ refresh_tokens : holds
    users ||--o{ audit_logs : generates
    users ||--o| students : linked_to
    users ||--o| faculty : linked_to
    users ||--o{ announcements : creates
    users ||--o{ documents : uploads

    departments ||--o{ students : enrolls
    departments ||--o{ faculty : employs
    departments ||--o{ courses : offers
    departments ||--o{ announcements : targets

    faculty ||--o{ faculty_courses : assigned_to
    courses ||--o{ faculty_courses : taught_by

    students ||--o{ enrollments : registers
    courses ||--o{ enrollments : contains

    students ||--o{ attendance : marked_for
    courses ||--o{ attendance : recorded_in
    faculty ||--o{ attendance : marked_by

    courses ||--o{ examinations : defines
    examinations ||--o{ marks : evaluates
    students ||--o{ marks : earns
    faculty ||--o{ marks : enters

    courses ||--o{ announcements : scoped_to
    students ||--o{ documents : attaches
```

---

## 2. Table Specifications (Data Dictionary)

All tables include `created_at` (`TIMESTAMP DEFAULT CURRENT_TIMESTAMP`) and, for mutable entities, `updated_at` (`TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP`) stored in **UTC**.

### 2.1 Identity & Access Control

#### `users`
Central authentication table for every account (Admin, Faculty, Student).

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | Surrogate key |
| `email` | `VARCHAR(150)` | NOT NULL, UNIQUE | Login identifier (lowercased) |
| `password_hash` | `VARCHAR(255)` | NOT NULL | BCrypt hash (never plain text) |
| `full_name` | `VARCHAR(120)` | NOT NULL | Display name |
| `phone` | `VARCHAR(20)` | NULL | Contact phone |
| `avatar_document_id` | `BIGINT` | NULL, INDEX | Logical ref to `documents.id` (avoids circular FK during insert) |
| `active` | `BOOLEAN` | NOT NULL DEFAULT TRUE | Soft deactivation |
| `must_change_password` | `BOOLEAN` | NOT NULL DEFAULT FALSE | Optional onboarding flag |
| `last_login_at` | `TIMESTAMP` | NULL | Last successful authentication |
| `created_at` / `updated_at` | `TIMESTAMP` | NOT NULL | Audit timestamps |

#### `roles`
Reference lookup table seeded by `V2__seed_roles.sql`.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `name` | `VARCHAR(30)` | NOT NULL, UNIQUE | `ROLE_ADMIN`, `ROLE_FACULTY`, `ROLE_STUDENT` |
| `description` | `VARCHAR(255)` | NULL | Human-readable purpose |

#### `user_roles`
Join table supporting role assignment (composite PK prevents duplicates).

| Column | Type | Constraints |
|--------|------|-------------|
| `user_id` | `BIGINT` | PK, FK → `users(id)` ON DELETE CASCADE |
| `role_id` | `BIGINT` | PK, FK → `roles(id)` ON DELETE RESTRICT |
| `assigned_at` | `TIMESTAMP` | NOT NULL DEFAULT CURRENT_TIMESTAMP |

#### `refresh_tokens`
Stores SHA-256 hashes of issued refresh tokens for rotation, revocation, and reuse detection.

| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `user_id` | `BIGINT` | NOT NULL, FK → `users(id)` ON DELETE CASCADE | |
| `token_hash` | `CHAR(64)` | NOT NULL, UNIQUE | Hex SHA-256 hash |
| `expires_at` | `TIMESTAMP` | NOT NULL | |
| `revoked_at` | `TIMESTAMP` | NULL | Populated on logout/rotation |
| `replaced_by_token_hash` | `CHAR(64)` | NULL | Supports reuse detection |
| `user_agent` | `VARCHAR(255)` | NULL | Device context |
| `ip_address` | `VARCHAR(45)` | NULL | Supports IPv4/IPv6 |
| `created_at` | `TIMESTAMP` | NOT NULL | |

---

### 2.2 Institutional Structure

#### `departments`
| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `code` | `VARCHAR(20)` | NOT NULL, UNIQUE | e.g., `CSE`, `ECE`, `ME`, `IT`, `CIVIL` |
| `name` | `VARCHAR(120)` | NOT NULL, UNIQUE | Full department name |
| `description` | `VARCHAR(500)` | NULL | |
| `active` | `BOOLEAN` | NOT NULL DEFAULT TRUE | |
| `created_at` / `updated_at` | `TIMESTAMP` | NOT NULL | |

#### `students`
| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `user_id` | `BIGINT` | NOT NULL, UNIQUE, FK → `users(id)` | 1:1 with `users` |
| `registration_number` | `VARCHAR(30)` | NOT NULL, UNIQUE | e.g., `EDU2026CSE001` |
| `department_id` | `BIGINT` | NOT NULL, FK → `departments(id)` | |
| `semester` | `INT` | NOT NULL, CHECK `1..8` | Current semester |
| `academic_year` | `VARCHAR(9)` | NOT NULL | e.g., `2026-2027` |
| `enrollment_date` | `DATE` | NOT NULL | Admission date |
| `date_of_birth` | `DATE` | NULL | |
| `address` | `VARCHAR(300)` | NULL | Permitted student-editable field |
| `guardian_name` | `VARCHAR(120)` | NULL | |
| `guardian_phone` | `VARCHAR(20)` | NULL | |
| `status` | `ENUM('ACTIVE','INACTIVE','GRADUATED','SUSPENDED')` | NOT NULL DEFAULT `'ACTIVE'` | Soft lifecycle |
| `created_at` / `updated_at` | `TIMESTAMP` | NOT NULL | |

#### `faculty`
| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `user_id` | `BIGINT` | NOT NULL, UNIQUE, FK → `users(id)` | 1:1 with `users` |
| `employee_code` | `VARCHAR(30)` | NOT NULL, UNIQUE | e.g., `FAC2026001` |
| `department_id` | `BIGINT` | NOT NULL, FK → `departments(id)` | |
| `designation` | `VARCHAR(80)` | NOT NULL | e.g., `Assistant Professor`, `HOD` |
| `qualification` | `VARCHAR(120)` | NULL | e.g., `M.E. CSE`, `Ph.D.` |
| `joining_date` | `DATE` | NOT NULL | |
| `status` | `ENUM('ACTIVE','INACTIVE','ON_LEAVE')` | NOT NULL DEFAULT `'ACTIVE'` | |
| `created_at` / `updated_at` | `TIMESTAMP` | NOT NULL | |

#### `courses`
| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `course_code` | `VARCHAR(20)` | NOT NULL, UNIQUE | e.g., `CS301` |
| `course_name` | `VARCHAR(150)` | NOT NULL | |
| `description` | `TEXT` | NULL | Syllabus overview |
| `credits` | `DECIMAL(3,1)` | NOT NULL, CHECK `0.5..10.0` | Used in GPA/CGPA weighting |
| `department_id` | `BIGINT` | NOT NULL, FK → `departments(id)` | |
| `semester` | `INT` | NOT NULL, CHECK `1..8` | |
| `active` | `BOOLEAN` | NOT NULL DEFAULT TRUE | |
| `created_at` / `updated_at` | `TIMESTAMP` | NOT NULL | |

#### `faculty_courses`
Maps faculty members to assigned courses for a given academic year.
- Unique constraint: `UNIQUE (faculty_id, course_id, academic_year)` prevents duplicate assignments.

#### `enrollments`
Maps students to courses for a given academic year.
- Unique constraint: `UNIQUE (student_id, course_id, academic_year)` **prevents duplicate enrollments**.
- `status`: `ENUM('ENROLLED','DROPPED','COMPLETED')`.

---

### 2.3 Attendance, Examinations & Marks

#### `attendance`
| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `student_id` | `BIGINT` | NOT NULL, FK → `students(id)` | |
| `course_id` | `BIGINT` | NOT NULL, FK → `courses(id)` | |
| `marked_by_faculty_id` | `BIGINT` | NULL, FK → `faculty(id)` | NULL if marked by Admin |
| `attendance_date` | `DATE` | NOT NULL | |
| `status` | `ENUM('PRESENT','ABSENT','LATE')` | NOT NULL | |
| `remarks` | `VARCHAR(255)` | NULL | Optional note |
| `created_at` / `updated_at` | `TIMESTAMP` | NOT NULL | |

- **Duplicate prevention:** `UNIQUE (student_id, course_id, attendance_date)`.
- **Attendance percentage formula:**
  ```text
  percentage = ((count(PRESENT) + count(LATE)) / total_recorded_sessions) * 100
  ```
  Students strictly below **75.00%** trigger a **Low Attendance Warning** badge in dashboards and reports.

#### `examinations`
| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `course_id` | `BIGINT` | NOT NULL, FK → `courses(id)` | |
| `title` | `VARCHAR(120)` | NOT NULL | e.g., `Internal Assessment 1` |
| `exam_type` | `ENUM('INTERNAL','ASSIGNMENT','MIDTERM','SEMESTER')` | NOT NULL | |
| `academic_year` | `VARCHAR(9)` | NOT NULL | e.g., `2026-2027` |
| `exam_date` | `DATE` | NOT NULL | |
| `max_marks` | `DECIMAL(6,2)` | NOT NULL, CHECK `> 0` | e.g., `50.00`, `100.00` |
| `passing_marks` | `DECIMAL(6,2)` | NOT NULL, CHECK `>= 0` | CHECK `passing_marks <= max_marks` |
| `weightage_percent` | `DECIMAL(5,2)` | NOT NULL, CHECK `0..100` | Contribution to final course score |
| `created_at` / `updated_at` | `TIMESTAMP` | NOT NULL | |

#### `marks`
| Column | Type | Constraints | Notes |
|--------|------|-------------|-------|
| `id` | `BIGINT` | PK, AI | |
| `examination_id` | `BIGINT` | NOT NULL, FK → `examinations(id)` | |
| `student_id` | `BIGINT` | NOT NULL, FK → `students(id)` | |
| `marks_obtained` | `DECIMAL(6,2)` | NOT NULL, CHECK `>= 0` | Validated `<= examinations.max_marks` in service layer (MySQL `CHECK` cannot reference another table) |
| `grade_letter` | `VARCHAR(4)` | NULL | Computed server-side on write |
| `grade_point` | `DECIMAL(4,2)` | NULL | `0.00` to `10.00` (widened in Flyway `V3`) |
| `remarks` | `VARCHAR(255)` | NULL | |
| `entered_by_user_id` | `BIGINT` | NULL, FK → `users(id)` | Accountability |
| `created_at` / `updated_at` | `TIMESTAMP` | NOT NULL | |

- **Duplicate prevention:** `UNIQUE (examination_id, student_id)`.

---

### 2.4 Communication, Files & Auditing

#### `announcements`
Supports three visibility scopes via `scope`:
- `INSTITUTION`: `department_id IS NULL` and `course_id IS NULL`
- `DEPARTMENT`: `department_id IS NOT NULL` and `course_id IS NULL`
- `COURSE`: `course_id IS NOT NULL`

Strictly validated in `AnnouncementService` before insert/update (kept out of a SQL `CHECK` constraint because MySQL 8 disallows `CHECK` constraints referencing columns with `ON DELETE SET NULL` foreign keys).

#### `documents`
Stores metadata for student avatars and permitted academic files (`PROFILE_PICTURE`, `ID_PROOF`, `TRANSCRIPT`, `ASSIGNMENT_FILE`, `OTHER`). Actual bytes live in local disk (dev) or a private AWS S3 bucket (prod) referenced by `storage_key`.

#### `audit_logs`
Append-only operational trail capturing `actor_user_id`, `action` (e.g., `STUDENT_CREATED`, `MARKS_UPDATED`, `LOGIN_FAILED`, `DOCUMENT_DOWNLOADED`), `entity_type`, `entity_id`, `details_json`, `ip_address`, and `created_at`.

---

## 3. Documented Grading Policy & GPA / CGPA Calculation

EduCloud uses a configurable **10-point CBCS-style grading scale** (percentage calculated as `(marks_obtained / max_marks) * 100`):

| Percentage Range | Letter Grade | Grade Point | Status |
|------------------|--------------|-------------|--------|
| 90% – 100% | `O` | `10.0` | Outstanding |
| 80% – 89.99% | `A+` | `9.0` | Excellent |
| 70% – 79.99% | `A` | `8.0` | Very Good |
| 60% – 69.99% | `B+` | `7.0` | Good |
| 50% – 59.99% | `B` | `6.0` | Above Average |
| 40% – 49.99% | `C` | `5.0` | Pass |
| < 40% | `F` | `0.0` | Fail |

**Course Final Score:** Weighted average of a student's exams in that course (normalized to 100% if weights sum to less than 100 during an active semester).

**Semester GPA (SGPA):**
$$\text{SGPA} = \frac{\sum_{i=1}^{n} (\text{Credits}_i \times \text{GradePoint}_i)}{\sum_{i=1}^{n} \text{Credits}_i}$$

**Cumulative GPA (CGPA):** Same credit-weighted formula across **all completed semesters**. Results are rounded half-up to 2 decimal places (`BigDecimal` in Java — never floating-point `double` for grades!).

---

## 4. Indexing Strategy

Key composite indexes support EduCloud's hottest queries:
- `idx_students_dept_sem_status (department_id, semester, status)` — admin filter/pagination lists.
- `idx_enrollments_course_year (course_id, academic_year)` — faculty course rosters.
- `idx_attendance_course_date (course_id, attendance_date)` — bulk attendance loading & monthly summaries.
- `idx_attendance_student_course (student_id, course_id)` — fast student percentage aggregation.
- `idx_marks_student (student_id)` — student transcript & GPA computation.
- `idx_announcements_scope_pub (scope, department_id, course_id, published_at)` — role-based newsfeed.
- `idx_refresh_tokens_user_active (user_id, revoked_at, expires_at)` — token cleanup & reuse revocation.
- `idx_audit_logs_created (created_at)` & `idx_audit_logs_actor (actor_user_id, created_at)` — admin monitoring view.

---

## 5. Flyway Migration Organization

| Location | Contents | Runs In |
|----------|----------|---------|
| `db/migration/V1__init_schema.sql` | All 16 tables, FKs, `CHECK`, `UNIQUE`, indexes | `dev`, `test`, `prod` |
| `db/migration/V2__seed_roles.sql` | Core RBAC roles only (no users/passwords) | `dev`, `test`, `prod` |
| `db/dev/V99__seed_dev_data.sql` *(Day 2)* | 5 depts, 10 faculty, 50 students, 15 courses, sample data, 3 dev accounts | **`dev` only** |
