package com.educloud.dto.mark;

import java.math.BigDecimal;
import java.util.List;

public record StudentTranscriptResponse(
        Long studentId,
        String registrationNumber,
        String studentName,
        String departmentCode,
        String departmentName,
        Integer currentSemester,
        BigDecimal cgpa,
        BigDecimal totalCredits,
        List<SemesterResult> semesters
) {
    public record SemesterResult(
            Integer semester,
            BigDecimal sgpa,
            BigDecimal credits,
            List<CourseResult> courses
    ) {
    }

    public record CourseResult(
            Long courseId,
            String courseCode,
            String courseName,
            BigDecimal credits,
            BigDecimal percentage,
            String gradeLetter,
            BigDecimal gradePoint,
            boolean passed
    ) {
    }
}
