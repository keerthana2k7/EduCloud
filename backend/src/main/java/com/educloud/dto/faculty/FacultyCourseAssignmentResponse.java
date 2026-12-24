package com.educloud.dto.faculty;

import java.math.BigDecimal;
import java.time.Instant;

public record FacultyCourseAssignmentResponse(
        Long assignmentId,
        Long facultyId,
        String facultyName,
        String employeeCode,
        Long courseId,
        String courseCode,
        String courseName,
        BigDecimal credits,
        Integer semester,
        String departmentCode,
        String academicYear,
        Instant assignedAt
) {
}
