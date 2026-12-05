package com.ecommerce.audit.dto;

import com.ecommerce.audit.domain.AuditLog;
import java.time.LocalDateTime;

public record AuditLogResponse(Long id, String service, String entity, String entityId, String action,
                               String username, String details, LocalDateTime timestamp) {

    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getService(), log.getEntity(), log.getEntityId(),
                log.getAction(), log.getUsername(), log.getDetails(), log.getTimestamp());
    }
}
