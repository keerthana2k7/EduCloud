package com.educloud.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

public record AdminDashboardResponse(
        long totalStudents,
        long activeStudents,
        long totalFaculty,
        long activeFaculty,
        long activeCourses,
        long totalDepartments,
        BigDecimal overallAttendancePercentage,
        long lowAttendanceCount,
        long totalAuditEvents,
        List<DepartmentDistributionItem> studentsByDepartment
) {
    public record DepartmentDistributionItem(
            String departmentCode,
            String departmentName,
            long studentCount
    ) {
    }
}
