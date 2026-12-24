package com.educloud.dto.faculty;

import com.educloud.entity.enums.FacultyStatus;

import java.time.Instant;
import java.time.LocalDate;

public record FacultyResponse(
        Long id,
        Long userId,
        String employeeCode,
        String fullName,
        String email,
        String phone,
        Long departmentId,
        String departmentCode,
        String departmentName,
        String designation,
        String qualification,
        LocalDate joiningDate,
        FacultyStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
