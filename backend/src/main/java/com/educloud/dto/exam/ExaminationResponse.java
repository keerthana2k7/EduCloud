package com.educloud.dto.exam;

import com.educloud.entity.enums.ExamType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record ExaminationResponse(
        Long id,
        Long courseId,
        String courseCode,
        String courseName,
        String title,
        ExamType examType,
        String academicYear,
        LocalDate examDate,
        BigDecimal maxMarks,
        BigDecimal passingMarks,
        BigDecimal weightagePercent,
        Instant createdAt
) {
}
