package com.educloud.dto.announcement;

import com.educloud.entity.enums.AnnouncementPriority;
import com.educloud.entity.enums.AnnouncementScope;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record AnnouncementRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 180)
        String title,

        @NotBlank(message = "Content is required")
        @Size(max = 5000)
        String content,

        @NotNull(message = "Scope is required")
        AnnouncementScope scope,

        AnnouncementPriority priority,

        Long departmentId,

        Long courseId,

        Instant expiresAt
) {
}
