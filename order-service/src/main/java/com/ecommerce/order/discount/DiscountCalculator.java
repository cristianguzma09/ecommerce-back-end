package com.ecommerce.order.discount;

import com.ecommerce.order.domain.DiscountConfig;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

/**
 * Aplica las reglas de descuento de la prueba:
 * <ul>
 *   <li>Los descuentos solo aplican si la orden se registra dentro del rango de tiempo parametrizado.</li>
 *   <li>Orden normal: 10%. Pedido aleatorio: 50% (en lugar del 10%).</li>
 *   <li>Cliente frecuente: 5% adicional (acumulable).</li>
 * </ul>
 */
@Component
public class DiscountCalculator {

    private final List<DiscountRule> rules;

    public DiscountCalculator(List<DiscountRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public DiscountResult calculate(DiscountConfig config, DiscountContext context) {
        if (config == null || !config.isWithinRange(context.orderDate())) {
            return DiscountResult.none();
        }
        List<DiscountType> applied = rules.stream()
                .map(rule -> rule.evaluate(context))
                .flatMap(Optional::stream)
                .toList();
        BigDecimal percent = applied.stream().map(DiscountType::percent).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new DiscountResult(percent, applied);
    }
}
