package com.ecommerce.order.dto;

import com.ecommerce.order.domain.DiscountConfig;
import java.time.LocalDateTime;

/**
 * Configuracion de descuentos vigente.
 *
 * @param currentlyActive true si en este momento una orden recibiria descuento
 */
public record DiscountConfigResponse(LocalDateTime startDate, LocalDateTime endDate, boolean active,
                                     int frequentCustomerMinOrders, boolean currentlyActive) {

    public static DiscountConfigResponse from(DiscountConfig c, LocalDateTime now) {
        return new DiscountConfigResponse(c.getStartDate(), c.getEndDate(), c.isActive(),
                c.getFrequentCustomerMinOrders(), c.isWithinRange(now));
    }
}
