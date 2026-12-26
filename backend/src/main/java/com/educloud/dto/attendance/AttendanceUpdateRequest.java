package com.educloud.dto.attendance;

import com.educloud.entity.enums.AttendanceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AttendanceUpdateRequest(
        @NotNull(message = "Attendance status is required")
        AttendanceStatus status,

        @Size(max = 255)
        String remarks
) {
}
