package com.ecommerce.order.service;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.order.domain.DiscountConfig;
import com.ecommerce.order.dto.DiscountConfigRequest;
import com.ecommerce.order.dto.DiscountConfigResponse;
import com.ecommerce.order.repository.DiscountConfigRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consulta y parametrizacion del rango de tiempo de descuentos. */
@Service
public class DiscountConfigService {

    private final DiscountConfigRepository repository;
    private final AuditPublisher audit;
    private final Clock clock;

    public DiscountConfigService(DiscountConfigRepository repository, AuditPublisher audit, Clock clock) {
        this.repository = repository;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DiscountConfig current() {
        return repository.findById(DiscountConfig.SINGLETON_ID).orElse(null);
    }

    @Transactional(readOnly = true)
    public DiscountConfigResponse get() {
        DiscountConfig config = current();
        if (config == null) {
            throw BusinessException.notFound("No hay configuracion de descuentos");
        }
        return DiscountConfigResponse.from(config, LocalDateTime.now(clock));
    }

    @Transactional
    public DiscountConfigResponse update(DiscountConfigRequest request) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw BusinessException.badRequest("La fecha final debe ser posterior a la fecha inicial");
        }
        DiscountConfig config = repository.findById(DiscountConfig.SINGLETON_ID).orElseGet(DiscountConfig::new);
        config.setStartDate(request.startDate());
        config.setEndDate(request.endDate());
        config.setActive(request.active());
        if (request.frequentCustomerMinOrders() != null) {
            config.setFrequentCustomerMinOrders(request.frequentCustomerMinOrders());
        }
        DiscountConfig saved = repository.save(config);
        audit.publish("DISCOUNT_CONFIG", saved.getId(), "UPDATE",
                "Rango " + saved.getStartDate() + " a " + saved.getEndDate() + ", activo=" + saved.isActive()
                        + ", minimo ordenes cliente frecuente=" + saved.getFrequentCustomerMinOrders());
        return DiscountConfigResponse.from(saved, LocalDateTime.now(clock));
    }
}
