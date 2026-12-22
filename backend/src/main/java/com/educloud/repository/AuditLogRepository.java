package com.educloud.repository;

import com.educloud.entity.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query(
            value = """
                    SELECT al FROM AuditLog al
                    LEFT JOIN FETCH al.actorUser
                    WHERE (:action IS NULL OR al.action = :action)
                      AND (:entityType IS NULL OR al.entityType = :entityType)
                    ORDER BY al.createdAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(al) FROM AuditLog al
                    WHERE (:action IS NULL OR al.action = :action)
                      AND (:entityType IS NULL OR al.entityType = :entityType)
                    """
    )
    Page<AuditLog> searchLogs(
            @Param("action") String action,
            @Param("entityType") String entityType,
            Pageable pageable
    );
}
