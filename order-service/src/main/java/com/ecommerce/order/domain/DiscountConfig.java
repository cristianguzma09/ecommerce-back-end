package com.ecommerce.order.domain;

import com.ecommerce.common.jpa.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Parametrizacion de descuentos (registro unico con id = 1): rango de fechas en el que aplican los
 * descuentos y numero minimo de ordenes previas para considerar a un cliente frecuente.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "discount_config")
public class DiscountConfig extends AuditableEntity {

    public static final long SINGLETON_ID = 1L;

    @Id
    private Long id = SINGLETON_ID;

    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDateTime endDate;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "frequent_customer_min_orders", nullable = false)
    private int frequentCustomerMinOrders = 3;

    /** Indica si la fecha dada esta dentro del rango parametrizado (limites inclusivos). */
    public boolean isWithinRange(LocalDateTime moment) {
        return active && moment != null && !moment.isBefore(startDate) && !moment.isAfter(endDate);
    }
}
