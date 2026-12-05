package com.ecommerce.common.audit;

/**
 * Evento de auditoria enviado al audit-service.
 *
 * @param service  microservicio que origina el evento
 * @param entity   entidad afectada (USER, PRODUCT, INVENTORY, ORDER, ...)
 * @param entityId identificador de la entidad
 * @param action   accion realizada (CREATE, UPDATE, DELETE, LOGIN, ...)
 * @param username usuario que realizo la accion
 * @param details  detalle legible de la accion
 */
public record AuditEvent(String service, String entity, String entityId, String action,
                         String username, String details) {
}
