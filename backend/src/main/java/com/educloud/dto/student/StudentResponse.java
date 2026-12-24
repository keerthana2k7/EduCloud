package com.educloud.dto.student;

import com.educloud.entity.enums.StudentStatus;

import java.time.Instant;
import java.time.LocalDate;

public record StudentResponse(
        Long id,
        Long userId,
        String registrationNumber,
        String fullName,
        String email,
        String phone,
        Long departmentId,
        String departmentCode,
        String departmentName,
        Integer semester,
        String academicYear,
        LocalDate enrollmentDate,
        LocalDate dateOfBirth,
        String address,
        String guardianName,
        String guardianPhone,
        StudentStatus status,
        Long avatarDocumentId,
        Instant createdAt,
        Instant updatedAt
) {
}
