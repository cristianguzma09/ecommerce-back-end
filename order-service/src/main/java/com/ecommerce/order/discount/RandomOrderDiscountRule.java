package com.ecommerce.order.discount;

import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** 50% para ordenes generadas con la funcion de pedido aleatorio. */
@Component
@Order(2)
public class RandomOrderDiscountRule implements DiscountRule {

    @Override
    public Optional<DiscountType> evaluate(DiscountContext context) {
        return context.randomOrder() ? Optional.of(DiscountType.RANDOM_ORDER_50) : Optional.empty();
    }
}
