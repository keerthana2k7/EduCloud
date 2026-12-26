package com.educloud.dto.exam;

import com.educloud.entity.enums.ExamType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExaminationRequest(
        @NotNull(message = "Course ID is required")
        Long courseId,

        @NotBlank(message = "Examination title is required")
        @Size(max = 120)
        String title,

        @NotNull(message = "Examination type is required")
        ExamType examType,

        @NotBlank(message = "Academic year is required")
        @Pattern(regexp = "^\\d{4}-\\d{4}$", message = "Academic year must follow YYYY-YYYY format")
        String academicYear,

        @NotNull(message = "Exam date is required")
        LocalDate examDate,

        @NotNull(message = "Maximum marks are required")
        @DecimalMin(value = "0.01", message = "Maximum marks must be greater than 0")
        BigDecimal maxMarks,

        @NotNull(message = "Passing marks are required")
        @DecimalMin(value = "0.00", message = "Passing marks must not be negative")
        BigDecimal passingMarks,

        @DecimalMin(value = "0.00", message = "Weightage must be between 0 and 100")
        @DecimalMax(value = "100.00", message = "Weightage must be between 0 and 100")
        BigDecimal weightagePercent
) {
}
