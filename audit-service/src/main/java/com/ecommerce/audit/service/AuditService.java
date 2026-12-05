package com.ecommerce.audit.service;

import com.ecommerce.audit.domain.AuditLog;
import com.ecommerce.audit.dto.AuditEventRequest;
import com.ecommerce.audit.dto.AuditLogResponse;
import com.ecommerce.audit.dto.AuditSearchCriteria;
import com.ecommerce.audit.repository.AuditLogRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Almacenamiento y consulta de la bitacora de auditoria. */
@Service
public class AuditService {

    static final int MAX_RESULTS = 500;
    static final int MAX_DETAILS = 1000;

    private final AuditLogRepository repository;
    private final Clock clock;

    public AuditService(AuditLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public AuditLogResponse record(AuditEventRequest request) {
        AuditLog log = new AuditLog();
        log.setService(request.service());
        log.setEntity(request.entity().toUpperCase(Locale.ROOT));
        log.setEntityId(request.entityId());
        log.setAction(request.action().toUpperCase(Locale.ROOT));
        log.setUsername(request.username());
        String details = request.details();
        log.setDetails(details != null && details.length() > MAX_DETAILS ? details.substring(0, MAX_DETAILS) : details);
        log.setTimestamp(LocalDateTime.now(clock));
        return AuditLogResponse.from(repository.save(log));
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> search(AuditSearchCriteria criteria) {
        return repository.findAll(toSpecification(criteria),
                        PageRequest.of(0, MAX_RESULTS, Sort.by(Sort.Direction.DESC, "timestamp", "id")))
                .map(AuditLogResponse::from)
                .getContent();
    }

    static Specification<AuditLog> toSpecification(AuditSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (c.entity() != null && !c.entity().isBlank()) {
                predicates.add(cb.equal(root.get("entity"), c.entity().toUpperCase(Locale.ROOT)));
            }
            if (c.username() != null && !c.username().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("username")),
                        "%" + c.username().toLowerCase(Locale.ROOT) + "%"));
            }
            if (c.action() != null && !c.action().isBlank()) {
                predicates.add(cb.equal(root.get("action"), c.action().toUpperCase(Locale.ROOT)));
            }
            if (c.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("timestamp"), c.from()));
            }
            if (c.to() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("timestamp"), c.to()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
