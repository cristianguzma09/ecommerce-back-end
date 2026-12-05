package com.ecommerce.order.discount;

import java.util.Optional;

/**
 * Regla de descuento (patron Strategy). Para agregar un nuevo descuento basta con crear un nuevo
 * componente que implemente esta interfaz.
 */
public interface DiscountRule {

    Optional<DiscountType> evaluate(DiscountContext context);
}
