package com.educloud.dto.announcement;

import com.educloud.entity.enums.AnnouncementPriority;
import com.educloud.entity.enums.AnnouncementScope;

import java.time.Instant;

public record AnnouncementResponse(
        Long id,
        String title,
        String content,
        AnnouncementScope scope,
        AnnouncementPriority priority,
        Long departmentId,
        String departmentCode,
        Long courseId,
        String courseCode,
        Long createdByUserId,
        String createdByName,
        Instant publishedAt,
        Instant expiresAt,
        boolean active
) {
}
