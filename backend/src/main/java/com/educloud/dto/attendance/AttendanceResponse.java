package com.educloud.dto.attendance;

import com.educloud.entity.enums.AttendanceStatus;

import java.time.Instant;
import java.time.LocalDate;

public record AttendanceResponse(
        Long id,
        Long studentId,
        String registrationNumber,
        String studentName,
        Long courseId,
        String courseCode,
        String courseName,
        LocalDate attendanceDate,
        AttendanceStatus status,
        String remarks,
        Long markedByFacultyId,
        String markedByName,
        Instant updatedAt
) {
}
