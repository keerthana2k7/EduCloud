package com.educloud.dto.attendance;

import java.math.BigDecimal;
import java.util.List;

public record AttendanceSummaryResponse(
        Long studentId,
        String registrationNumber,
        String studentName,
        long totalSessions,
        long attendedSessions,
        BigDecimal overallPercentage,
        boolean hasWarning,
        BigDecimal warningThreshold,
        List<CourseAttendanceItem> courses
) {
    public record CourseAttendanceItem(
            Long courseId,
            String courseCode,
            String courseName,
            long totalSessions,
            long attendedSessions,
            BigDecimal percentage,
            boolean lowAttendanceWarning
    ) {
    }
}
