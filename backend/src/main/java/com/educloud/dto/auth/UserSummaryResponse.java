package com.educloud.dto.auth;

import java.util.List;

public record UserSummaryResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        List<String> roles,
        boolean mustChangePassword,
        Long studentId,
        Long facultyId
) {
}
