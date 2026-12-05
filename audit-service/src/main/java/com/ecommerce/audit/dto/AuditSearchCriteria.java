package com.ecommerce.audit.dto;

import java.time.LocalDateTime;

public record AuditSearchCriteria(String entity, String username, String action, LocalDateTime from,
                                  LocalDateTime to) {
}
