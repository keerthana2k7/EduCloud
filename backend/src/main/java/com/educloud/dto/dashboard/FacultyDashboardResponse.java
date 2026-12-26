package com.educloud.dto.dashboard;

import java.util.List;

public record FacultyDashboardResponse(
        Long facultyId,
        String employeeCode,
        String departmentName,
        long assignedCourseCount,
        long totalEnrolledStudents,
        long lowAttendanceStudentsCount,
        List<AssignedCourseOverview> courses
) {
    public record AssignedCourseOverview(
            Long courseId,
            String courseCode,
            String courseName,
            Integer semester,
            String academicYear,
            long enrolledCount
    ) {
    }
}
