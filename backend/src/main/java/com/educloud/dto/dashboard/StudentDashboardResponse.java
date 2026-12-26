package com.educloud.dto.dashboard;

import com.educloud.dto.attendance.AttendanceSummaryResponse;

import java.math.BigDecimal;
import java.util.List;

public record StudentDashboardResponse(
        Long studentId,
        String registrationNumber,
        String departmentName,
        Integer semester,
        long enrolledCourseCount,
        BigDecimal overallAttendancePercentage,
        boolean lowAttendanceWarning,
        BigDecimal cgpa,
        long recentAnnouncementsCount,
        List<AttendanceSummaryResponse.CourseAttendanceItem> courseAttendance
) {
}
