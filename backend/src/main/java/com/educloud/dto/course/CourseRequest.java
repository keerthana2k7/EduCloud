package com.educloud.dto.course;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CourseRequest(
        @NotBlank(message = "Course code is required")
        @Size(max = 20)
        String courseCode,

        @NotBlank(message = "Course name is required")
        @Size(max = 150)
        String courseName,

        @Size(max = 2000)
        String description,

        @NotNull(message = "Credits are required")
        @DecimalMin(value = "0.5", message = "Credits must be at least 0.5")
        @DecimalMax(value = "10.0", message = "Credits must not exceed 10.0")
        BigDecimal credits,

        @NotNull(message = "Department is required")
        Long departmentId,

        @NotNull(message = "Semester is required")
        @Min(value = 1, message = "Semester must be between 1 and 8")
        @Max(value = 8, message = "Semester must be between 1 and 8")
        Integer semester,

        Boolean active
) {
}
