package com.educloud.dto.enrollment;

import com.educloud.entity.enums.EnrollmentStatus;
import jakarta.validation.constraints.NotNull;

public record EnrollmentStatusUpdateRequest(
        @NotNull(message = "Status is required")
        EnrollmentStatus status
) {
}
