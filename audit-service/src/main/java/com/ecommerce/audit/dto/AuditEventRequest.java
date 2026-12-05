package com.ecommerce.audit.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuditEventRequest(@NotBlank @Size(max = 50) String service,
                                @NotBlank @Size(max = 50) String entity,
                                @Size(max = 50) String entityId,
                                @NotBlank @Size(max = 30) String action,
                                @NotBlank @Size(max = 50) String username,
                                String details) {
}
