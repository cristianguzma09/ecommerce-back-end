package com.ecommerce.audit.web;

import com.ecommerce.audit.dto.AuditEventRequest;
import com.ecommerce.audit.dto.AuditLogResponse;
import com.ecommerce.audit.service.AuditService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Recepcion de eventos desde los demas microservicios (red interna, no expuesto por el gateway). */
@Hidden
@RestController
@RequestMapping("/internal/audit")
public class InternalAuditController {

    private final AuditService auditService;

    public InternalAuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AuditLogResponse record(@Valid @RequestBody AuditEventRequest request) {
        return auditService.record(request);
    }
}
