package com.educloud.dto.mark;

import com.educloud.entity.enums.ExamType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record MarkResponse(
        Long id,
        Long examinationId,
        String examinationTitle,
        ExamType examType,
        LocalDate examDate,
        Long courseId,
        String courseCode,
        String courseName,
        Integer semester,
        BigDecimal credits,
        Long studentId,
        String registrationNumber,
        String studentName,
        BigDecimal marksObtained,
        BigDecimal maxMarks,
        BigDecimal passingMarks,
        BigDecimal percentage,
        String gradeLetter,
        BigDecimal gradePoint,
        boolean passed,
        String remarks,
        Instant updatedAt
) {
}
