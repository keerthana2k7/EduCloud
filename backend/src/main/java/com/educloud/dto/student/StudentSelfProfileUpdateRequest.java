package com.educloud.dto.student;

import jakarta.validation.constraints.Size;

/**
 * Restricted self-update DTO for students (cannot change department, semester,
 * registration number, email, or status).
 */
public record StudentSelfProfileUpdateRequest(
        @Size(max = 20)
        String phone,

        @Size(max = 300)
        String address,

        @Size(max = 120)
        String guardianName,

        @Size(max = 20)
        String guardianPhone
) {
}
