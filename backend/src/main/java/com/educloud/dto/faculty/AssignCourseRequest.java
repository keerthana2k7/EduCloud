package com.educloud.dto.faculty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AssignCourseRequest(
        @NotNull(message = "Course ID is required")
        Long courseId,

        @NotBlank(message = "Academic year is required")
        @Pattern(regexp = "^\\d{4}-\\d{4}$", message = "Academic year must follow YYYY-YYYY format")
        String academicYear
) {
}
