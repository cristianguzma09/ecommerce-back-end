package com.ecommerce.order.discount;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Resultado del calculo de descuentos.
 *
 * @param percent porcentaje total a descontar (suma de los descuentos aplicados)
 * @param applied descuentos aplicados
 */
public record DiscountResult(BigDecimal percent, List<DiscountType> applied) {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    public DiscountResult {
        applied = List.copyOf(applied);
    }

    public static DiscountResult none() {
        return new DiscountResult(BigDecimal.ZERO, List.of());
    }

    /** Valor del descuento sobre el subtotal, redondeado a 2 decimales. */
    public BigDecimal amountFor(BigDecimal subtotal) {
        return subtotal.multiply(percent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }
}
