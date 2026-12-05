package com.ecommerce.audit.web;

import com.ecommerce.audit.dto.AuditLogResponse;
import com.ecommerce.audit.dto.AuditSearchCriteria;
import com.ecommerce.audit.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auditoria", description = "Consulta de la bitacora de auditoria (ADMIN)")
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @Operation(summary = "Buscar eventos de auditoria (maximo 500, mas recientes primero)")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public List<AuditLogResponse> search(
            @RequestParam(required = false) String entity,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return auditService.search(new AuditSearchCriteria(entity, username, action, from, to));
    }
}
