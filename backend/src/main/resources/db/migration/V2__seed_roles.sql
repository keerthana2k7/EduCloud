-- =============================================================================
-- EduCloud - Flyway Migration V2: Core RBAC Reference Roles
-- Safe to run in ALL environments (dev, test, prod).
-- Contains NO demo users or passwords.
-- =============================================================================

INSERT INTO roles (name, description) VALUES
    ('ROLE_ADMIN',   'Institution administrator with full system management access'),
    ('ROLE_FACULTY', 'Faculty member managing assigned courses, attendance, and marks'),
    ('ROLE_STUDENT', 'Student viewing personal profile, courses, attendance, and results');
