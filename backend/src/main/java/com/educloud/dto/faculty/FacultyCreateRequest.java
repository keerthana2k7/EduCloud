package com.educloud.dto.faculty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record FacultyCreateRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 120)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Valid email address is required")
        @Size(max = 150)
        String email,

        @NotBlank(message = "Initial password is required")
        @Size(min = 8, max = 128, message = "Password must be at least 8 characters")
        String initialPassword,

        @Size(max = 20)
        String phone,

        @NotBlank(message = "Employee code is required")
        @Size(max = 30)
        String employeeCode,

        @NotNull(message = "Department is required")
        Long departmentId,

        @NotBlank(message = "Designation is required")
        @Size(max = 80)
        String designation,

        @Size(max = 120)
        String qualification,

        @NotNull(message = "Joining date is required")
        LocalDate joiningDate
) {
}
