package com.ecommerce.order.discount;

import java.math.BigDecimal;

/** Descuentos definidos en la prueba y su porcentaje. */
public enum DiscountType {
    /** Toda orden registrada dentro del rango de tiempo parametrizado. */
    TIME_RANGE_10(new BigDecimal("10")),
    /** Orden generada con la funcion de pedido aleatorio (reemplaza al 10%). */
    RANDOM_ORDER_50(new BigDecimal("50")),
    /** Descuento adicional para clientes frecuentes. */
    FREQUENT_CUSTOMER_5(new BigDecimal("5"));

    private final BigDecimal percent;

    DiscountType(BigDecimal percent) {
        this.percent = percent;
    }

    public BigDecimal percent() {
        return percent;
    }
}
