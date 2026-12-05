package com.ecommerce.common.audit;

import com.ecommerce.common.security.CurrentUser;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Publica eventos de auditoria hacia el audit-service de forma asincrona.
 * Un fallo en la auditoria nunca interrumpe la operacion de negocio; se registra en el log.
 */
@Component
public class AuditPublisher implements DisposableBean {

    private static final Logger log = LoggerFactory.getLogger(AuditPublisher.class);

    private final RestClient restClient;
    private final String serviceName;
    private final boolean enabled;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public AuditPublisher(RestClient.Builder builder,
                          @Value("${app.audit.url:http://localhost:8085}") String auditUrl,
                          @Value("${app.audit.enabled:true}") boolean enabled,
                          @Value("${spring.application.name:unknown}") String serviceName) {
        this.restClient = builder.clone().baseUrl(auditUrl).build();
        this.serviceName = serviceName;
        this.enabled = enabled;
    }

    /** Registra una accion del usuario autenticado actual. */
    public void publish(String entity, Object entityId, String action, String details) {
        publishAs(CurrentUser.username(), entity, entityId, action, details);
    }

    /** Registra una accion indicando explicitamente el usuario (p. ej. intentos de login). */
    public void publishAs(String username, String entity, Object entityId, String action, String details) {
        AuditEvent event = new AuditEvent(serviceName, entity, entityId == null ? null : String.valueOf(entityId),
                action, username, details);
        log.info("AUDIT {}", event);
        if (!enabled) {
            return;
        }
        executor.submit(() -> send(event));
    }

    private void send(AuditEvent event) {
        try {
            restClient.post().uri("/internal/audit")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(event)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException ex) {
            log.warn("No se pudo enviar el evento de auditoria: {}", ex.getMessage());
        }
    }

    @Override
    public void destroy() {
        executor.shutdown();
    }
}
