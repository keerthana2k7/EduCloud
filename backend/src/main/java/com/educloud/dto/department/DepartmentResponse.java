package com.educloud.dto.department;

import java.time.Instant;

public record DepartmentResponse(
        Long id,
        String code,
        String name,
        String description,
        boolean active,
        Instant createdAt,
        Instant updatedAt
) {
}
