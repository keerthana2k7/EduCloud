package com.educloud.dto.course;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CourseResponse(
        Long id,
        String courseCode,
        String courseName,
        String description,
        BigDecimal credits,
        Long departmentId,
        String departmentCode,
        String departmentName,
        Integer semester,
        boolean active,
        long enrolledStudentCount,
        List<AssignedFacultySummary> assignedFaculty,
        Instant createdAt,
        Instant updatedAt
) {
    public record AssignedFacultySummary(
            Long assignmentId,
            Long facultyId,
            String employeeCode,
            String fullName,
            String academicYear
    ) {
    }
}
