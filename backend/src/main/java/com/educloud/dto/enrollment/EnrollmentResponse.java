package com.educloud.dto.enrollment;

import com.educloud.entity.enums.EnrollmentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record EnrollmentResponse(
        Long id,
        Long studentId,
        String registrationNumber,
        String studentName,
        Long courseId,
        String courseCode,
        String courseName,
        BigDecimal credits,
        Integer semester,
        String departmentCode,
        String academicYear,
        LocalDate enrolledOn,
        EnrollmentStatus status,
        Instant createdAt
) {
}
