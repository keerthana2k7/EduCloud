package com.educloud.dto.audit;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long actorUserId,
        String actorEmail,
        String action,
        String entityType,
        String entityId,
        String detailsJson,
        String ipAddress,
        Instant createdAt
) {
}
