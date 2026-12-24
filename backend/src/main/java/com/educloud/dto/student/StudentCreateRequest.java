package com.educloud.dto.student;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record StudentCreateRequest(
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

        @NotBlank(message = "Registration number is required")
        @Size(max = 30)
        String registrationNumber,

        @NotNull(message = "Department is required")
        Long departmentId,

        @NotNull(message = "Semester is required")
        @Min(value = 1, message = "Semester must be between 1 and 8")
        @Max(value = 8, message = "Semester must be between 1 and 8")
        Integer semester,

        @NotBlank(message = "Academic year is required")
        @Pattern(regexp = "^\\d{4}-\\d{4}$", message = "Academic year must follow YYYY-YYYY format")
        String academicYear,

        @NotNull(message = "Enrollment date is required")
        LocalDate enrollmentDate,

        LocalDate dateOfBirth,

        @Size(max = 300)
        String address,

        @Size(max = 120)
        String guardianName,

        @Size(max = 20)
        String guardianPhone
) {
}
