-- =============================================================================
-- EduCloud - Flyway Migration V3: Widen marks.grade_point to DECIMAL(4,2)
-- Fixes DECIMAL(3,2) overflow (max 9.99) when storing grade_point = 10.00 ('O').
-- =============================================================================

ALTER TABLE marks
    MODIFY COLUMN grade_point DECIMAL(4,2) NULL;
