package com.educloud.dto.department;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record DepartmentRequest(
        @NotBlank(message = "Department code is required")
        @Size(max = 20)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Department code may only contain letters, digits, hyphens, and underscores")
        String code,

        @NotBlank(message = "Department name is required")
        @Size(max = 120)
        String name,

        @Size(max = 500)
        String description,

        Boolean active
) {
}
