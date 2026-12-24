package com.educloud.dto.faculty;

import com.educloud.entity.enums.FacultyStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FacultyUpdateRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 120)
        String fullName,

        @Size(max = 20)
        String phone,

        @NotNull(message = "Department is required")
        Long departmentId,

        @NotBlank(message = "Designation is required")
        @Size(max = 80)
        String designation,

        @Size(max = 120)
        String qualification,

        @NotNull(message = "Status is required")
        FacultyStatus status
) {
}
