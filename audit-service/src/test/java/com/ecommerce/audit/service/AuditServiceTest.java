package com.ecommerce.audit.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.ecommerce.audit.domain.AuditLog;
import com.ecommerce.audit.dto.AuditEventRequest;
import com.ecommerce.audit.dto.AuditLogResponse;
import com.ecommerce.audit.repository.AuditLogRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    @Mock private AuditLogRepository repository;

    @Test
    @DisplayName("Normaliza entidad y accion, asigna fecha y recorta detalles largos")
    void recordsEvent() {
        AuditService service = new AuditService(repository,
                Clock.fixed(Instant.parse("2026-12-05T15:00:00Z"), ZoneOffset.UTC));
        when(repository.save(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        AuditLogResponse response = service.record(new AuditEventRequest("order-service", "order", "1", "create",
                "juan", "x".repeat(2000)));

        assertThat(response.entity()).isEqualTo("ORDER");
        assertThat(response.action()).isEqualTo("CREATE");
        assertThat(response.details()).hasSize(AuditService.MAX_DETAILS);
        assertThat(response.timestamp()).hasToString("2026-12-05T15:00");
    }
}
