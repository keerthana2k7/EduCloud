package com.educloud.dto.attendance;

import java.math.BigDecimal;

public record LowAttendanceWarningResponse(
        Long studentId,
        String registrationNumber,
        String studentName,
        String departmentCode,
        Long courseId,
        String courseCode,
        String courseName,
        long totalSessions,
        long attendedSessions,
        BigDecimal percentage
) {
}
