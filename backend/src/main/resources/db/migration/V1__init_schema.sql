-- =============================================================================
-- EduCloud - Cloud-Based Student Management System
-- Flyway Migration V1: Initial Normalized Schema (16 Tables, MySQL 8.0+)
-- Engine: InnoDB | Charset: utf8mb4 | Collation: utf8mb4_unicode_ci
-- =============================================================================

-- 1. users
CREATE TABLE users (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    email                VARCHAR(150) NOT NULL,
    password_hash        VARCHAR(255) NOT NULL,
    full_name            VARCHAR(120) NOT NULL,
    phone                VARCHAR(20)  NULL,
    avatar_document_id   BIGINT       NULL,
    active               BOOLEAN      NOT NULL DEFAULT TRUE,
    must_change_password BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at        TIMESTAMP    NULL,
    created_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    INDEX idx_users_active (active),
    INDEX idx_users_avatar_doc (avatar_document_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. roles
CREATE TABLE roles (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(30)  NOT NULL,
    description VARCHAR(255) NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_roles PRIMARY KEY (id),
    CONSTRAINT uq_roles_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. user_roles
CREATE TABLE user_roles (
    user_id     BIGINT    NOT NULL,
    role_id     BIGINT    NOT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT,
    INDEX idx_user_roles_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. departments
CREATE TABLE departments (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    code        VARCHAR(20)  NOT NULL,
    name        VARCHAR(120) NOT NULL,
    description VARCHAR(500) NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uq_departments_code UNIQUE (code),
    CONSTRAINT uq_departments_name UNIQUE (name),
    INDEX idx_departments_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. students
CREATE TABLE students (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    user_id             BIGINT       NOT NULL,
    registration_number VARCHAR(30)  NOT NULL,
    department_id       BIGINT       NOT NULL,
    semester            INT          NOT NULL,
    academic_year       VARCHAR(9)   NOT NULL,
    enrollment_date     DATE         NOT NULL,
    date_of_birth       DATE         NULL,
    address             VARCHAR(300) NULL,
    guardian_name       VARCHAR(120) NULL,
    guardian_phone      VARCHAR(20)  NULL,
    status              ENUM('ACTIVE', 'INACTIVE', 'GRADUATED', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_students PRIMARY KEY (id),
    CONSTRAINT uq_students_user UNIQUE (user_id),
    CONSTRAINT uq_students_reg_no UNIQUE (registration_number),
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_students_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT chk_students_semester CHECK (semester BETWEEN 1 AND 8),
    INDEX idx_students_dept_sem_status (department_id, semester, status),
    INDEX idx_students_status (status),
    INDEX idx_students_academic_year (academic_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. faculty
CREATE TABLE faculty (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    user_id       BIGINT       NOT NULL,
    employee_code VARCHAR(30)  NOT NULL,
    department_id BIGINT       NOT NULL,
    designation   VARCHAR(80)  NOT NULL,
    qualification VARCHAR(120) NULL,
    joining_date  DATE         NOT NULL,
    status        ENUM('ACTIVE', 'INACTIVE', 'ON_LEAVE') NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_faculty PRIMARY KEY (id),
    CONSTRAINT uq_faculty_user UNIQUE (user_id),
    CONSTRAINT uq_faculty_employee_code UNIQUE (employee_code),
    CONSTRAINT fk_faculty_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    INDEX idx_faculty_dept_status (department_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. courses
CREATE TABLE courses (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    course_code   VARCHAR(20)  NOT NULL,
    course_name   VARCHAR(150) NOT NULL,
    description   TEXT         NULL,
    credits       DECIMAL(3,1) NOT NULL,
    department_id BIGINT       NOT NULL,
    semester      INT          NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_courses PRIMARY KEY (id),
    CONSTRAINT uq_courses_code UNIQUE (course_code),
    CONSTRAINT fk_courses_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT chk_courses_credits CHECK (credits >= 0.5 AND credits <= 10.0),
    CONSTRAINT chk_courses_semester CHECK (semester BETWEEN 1 AND 8),
    INDEX idx_courses_dept_sem_active (department_id, semester, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. faculty_courses
CREATE TABLE faculty_courses (
    id            BIGINT     NOT NULL AUTO_INCREMENT,
    faculty_id    BIGINT     NOT NULL,
    course_id     BIGINT     NOT NULL,
    academic_year VARCHAR(9) NOT NULL,
    assigned_at   TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_faculty_courses PRIMARY KEY (id),
    CONSTRAINT uq_faculty_courses_assignment UNIQUE (faculty_id, course_id, academic_year),
    CONSTRAINT fk_faculty_courses_faculty FOREIGN KEY (faculty_id) REFERENCES faculty (id) ON DELETE RESTRICT,
    CONSTRAINT fk_faculty_courses_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE RESTRICT,
    INDEX idx_faculty_courses_course_year (course_id, academic_year)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. enrollments
CREATE TABLE enrollments (
    id            BIGINT     NOT NULL AUTO_INCREMENT,
    student_id    BIGINT     NOT NULL,
    course_id     BIGINT     NOT NULL,
    academic_year VARCHAR(9) NOT NULL,
    enrolled_on   DATE       NOT NULL,
    status        ENUM('ENROLLED', 'DROPPED', 'COMPLETED') NOT NULL DEFAULT 'ENROLLED',
    created_at    TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_enrollments PRIMARY KEY (id),
    CONSTRAINT uq_enrollments_student_course_year UNIQUE (student_id, course_id, academic_year),
    CONSTRAINT fk_enrollments_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_enrollments_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE RESTRICT,
    INDEX idx_enrollments_course_year (course_id, academic_year),
    INDEX idx_enrollments_student_status (student_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. attendance
CREATE TABLE attendance (
    id                   BIGINT       NOT NULL AUTO_INCREMENT,
    student_id           BIGINT       NOT NULL,
    course_id            BIGINT       NOT NULL,
    marked_by_faculty_id BIGINT       NULL,
    attendance_date      DATE         NOT NULL,
    status               ENUM('PRESENT', 'ABSENT', 'LATE') NOT NULL,
    remarks              VARCHAR(255) NULL,
    created_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at           TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_attendance PRIMARY KEY (id),
    CONSTRAINT uq_attendance_student_course_date UNIQUE (student_id, course_id, attendance_date),
    CONSTRAINT fk_attendance_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE RESTRICT,
    CONSTRAINT fk_attendance_faculty FOREIGN KEY (marked_by_faculty_id) REFERENCES faculty (id) ON DELETE SET NULL,
    INDEX idx_attendance_course_date (course_id, attendance_date),
    INDEX idx_attendance_student_course (student_id, course_id),
    INDEX idx_attendance_date_status (attendance_date, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. examinations
CREATE TABLE examinations (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    course_id         BIGINT       NOT NULL,
    title             VARCHAR(120) NOT NULL,
    exam_type         ENUM('INTERNAL', 'ASSIGNMENT', 'MIDTERM', 'SEMESTER') NOT NULL,
    academic_year     VARCHAR(9)   NOT NULL,
    exam_date         DATE         NOT NULL,
    max_marks         DECIMAL(6,2) NOT NULL,
    passing_marks     DECIMAL(6,2) NOT NULL,
    weightage_percent DECIMAL(5,2) NOT NULL DEFAULT 100.00,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_examinations PRIMARY KEY (id),
    CONSTRAINT fk_examinations_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE RESTRICT,
    CONSTRAINT chk_examinations_max_marks CHECK (max_marks > 0),
    CONSTRAINT chk_examinations_passing_marks CHECK (passing_marks >= 0 AND passing_marks <= max_marks),
    CONSTRAINT chk_examinations_weightage CHECK (weightage_percent >= 0 AND weightage_percent <= 100),
    INDEX idx_examinations_course_year (course_id, academic_year),
    INDEX idx_examinations_date (exam_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. marks
CREATE TABLE marks (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    examination_id     BIGINT       NOT NULL,
    student_id         BIGINT       NOT NULL,
    marks_obtained     DECIMAL(6,2) NOT NULL,
    grade_letter       VARCHAR(4)   NULL,
    grade_point        DECIMAL(3,2) NULL,
    remarks            VARCHAR(255) NULL,
    entered_by_user_id BIGINT       NULL,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_marks PRIMARY KEY (id),
    CONSTRAINT uq_marks_exam_student UNIQUE (examination_id, student_id),
    CONSTRAINT fk_marks_examination FOREIGN KEY (examination_id) REFERENCES examinations (id) ON DELETE RESTRICT,
    CONSTRAINT fk_marks_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE RESTRICT,
    CONSTRAINT fk_marks_entered_by FOREIGN KEY (entered_by_user_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_marks_obtained_non_negative CHECK (marks_obtained >= 0),
    CONSTRAINT chk_marks_grade_point_range CHECK (grade_point IS NULL OR (grade_point >= 0.00 AND grade_point <= 10.00)),
    INDEX idx_marks_student (student_id),
    INDEX idx_marks_exam (examination_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. announcements
-- Scope consistency (INSTITUTION / DEPARTMENT / COURSE) is strictly validated
-- in AnnouncementService before insert/update.
CREATE TABLE announcements (
    id                 BIGINT       NOT NULL AUTO_INCREMENT,
    title              VARCHAR(180) NOT NULL,
    content            TEXT         NOT NULL,
    scope              ENUM('INSTITUTION', 'DEPARTMENT', 'COURSE') NOT NULL,
    priority           ENUM('LOW', 'NORMAL', 'HIGH', 'URGENT') NOT NULL DEFAULT 'NORMAL',
    department_id      BIGINT       NULL,
    course_id          BIGINT       NULL,
    created_by_user_id BIGINT       NOT NULL,
    published_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at         TIMESTAMP    NULL,
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT pk_announcements PRIMARY KEY (id),
    CONSTRAINT fk_announcements_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE SET NULL,
    CONSTRAINT fk_announcements_course FOREIGN KEY (course_id) REFERENCES courses (id) ON DELETE SET NULL,
    CONSTRAINT fk_announcements_creator FOREIGN KEY (created_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    INDEX idx_announcements_scope_pub (scope, department_id, course_id, published_at),
    INDEX idx_announcements_active_pub (active, published_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. documents
CREATE TABLE documents (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    owner_user_id       BIGINT       NOT NULL,
    student_id          BIGINT       NULL,
    document_type       ENUM('PROFILE_PICTURE', 'ID_PROOF', 'TRANSCRIPT', 'ASSIGNMENT_FILE', 'OTHER') NOT NULL,
    original_filename   VARCHAR(255) NOT NULL,
    content_type        VARCHAR(120) NOT NULL,
    file_size_bytes     BIGINT       NOT NULL,
    storage_provider    ENUM('LOCAL', 'S3') NOT NULL DEFAULT 'LOCAL',
    storage_key         VARCHAR(500) NOT NULL,
    uploaded_by_user_id BIGINT       NOT NULL,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_documents PRIMARY KEY (id),
    CONSTRAINT uq_documents_storage_key UNIQUE (storage_key),
    CONSTRAINT fk_documents_owner FOREIGN KEY (owner_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_documents_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE SET NULL,
    CONSTRAINT fk_documents_uploader FOREIGN KEY (uploaded_by_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT chk_documents_file_size CHECK (file_size_bytes > 0),
    INDEX idx_documents_owner_type (owner_user_id, document_type),
    INDEX idx_documents_student (student_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. refresh_tokens
CREATE TABLE refresh_tokens (
    id                     BIGINT       NOT NULL AUTO_INCREMENT,
    user_id                BIGINT       NOT NULL,
    token_hash             CHAR(64)     NOT NULL,
    expires_at             TIMESTAMP    NOT NULL,
    revoked_at             TIMESTAMP    NULL,
    replaced_by_token_hash CHAR(64)     NULL,
    user_agent             VARCHAR(255) NULL,
    ip_address             VARCHAR(45)  NULL,
    created_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_refresh_tokens PRIMARY KEY (id),
    CONSTRAINT uq_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    INDEX idx_refresh_tokens_user_active (user_id, revoked_at, expires_at),
    INDEX idx_refresh_tokens_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. audit_logs
CREATE TABLE audit_logs (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    actor_user_id BIGINT       NULL,
    action        VARCHAR(80)  NOT NULL,
    entity_type   VARCHAR(60)  NOT NULL,
    entity_id     VARCHAR(64)  NULL,
    details_json  JSON         NULL,
    ip_address    VARCHAR(45)  NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_audit_logs PRIMARY KEY (id),
    CONSTRAINT fk_audit_logs_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_audit_logs_created (created_at),
    INDEX idx_audit_logs_actor (actor_user_id, created_at),
    INDEX idx_audit_logs_entity (entity_type, entity_id),
    INDEX idx_audit_logs_action (action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
