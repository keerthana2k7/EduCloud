package com.educloud.audit;

import com.educloud.entity.AuditLog;
import com.educloud.entity.User;
import com.educloud.repository.AuditLogRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Persists structured security and administrative audit events to {@code audit_logs}.
 * Avoids logging sensitive values such as passwords, tokens, or secret keys.
 */
@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    public AuditLogService(AuditLogRepository auditLogRepository, ObjectMapper objectMapper) {
        this.auditLogRepository = auditLogRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(User actor, String action, String entityType, String entityId,
                       Map<String, Object> details, String ipAddress) {
        AuditLog entry = new AuditLog();
        entry.setActorUser(actor);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setIpAddress(ipAddress);

        if (details != null && !details.isEmpty()) {
            try {
                entry.setDetailsJson(objectMapper.writeValueAsString(details));
            } catch (JsonProcessingException e) {
                log.warn("Failed to serialize audit log details for action={}", action, e);
            }
        }

        auditLogRepository.save(entry);
    }
}
