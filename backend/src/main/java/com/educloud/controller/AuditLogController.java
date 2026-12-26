package com.educloud.controller;

import com.educloud.dto.audit.AuditLogResponse;
import com.educloud.dto.common.PageResponse;
import com.educloud.entity.AuditLog;
import com.educloud.repository.AuditLogRepository;
import com.educloud.util.PaginationUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@Tag(name = "Audit Logs", description = "Immutable administrative and security event log (Admin only)")
public class AuditLogController {

    private final AuditLogRepository auditLogRepository;

    public AuditLogController(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    @Operation(summary = "Search and paginate audit logs (Admin only)")
    public ResponseEntity<PageResponse<AuditLogResponse>> searchAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String entityType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        Page<AuditLog> result = auditLogRepository.searchLogs(
                PaginationUtil.normalizeSearch(action),
                PaginationUtil.normalizeSearch(entityType),
                PageRequest.of(safePage, safeSize)
        );
        return ResponseEntity.ok(PageResponse.from(result, al -> new AuditLogResponse(
                al.getId(),
                al.getActorUser() != null ? al.getActorUser().getId() : null,
                al.getActorUser() != null ? al.getActorUser().getEmail() : null,
                al.getAction(),
                al.getEntityType(),
                al.getEntityId(),
                al.getDetailsJson(),
                al.getIpAddress(),
                al.getCreatedAt()
        )));
    }
}
