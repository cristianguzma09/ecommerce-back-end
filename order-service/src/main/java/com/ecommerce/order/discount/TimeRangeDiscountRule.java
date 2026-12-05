package com.ecommerce.order.discount;

import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** 10% para ordenes normales registradas dentro del rango (el pedido aleatorio tiene su propio 50%). */
@Component
@Order(1)
public class TimeRangeDiscountRule implements DiscountRule {

    @Override
    public Optional<DiscountType> evaluate(DiscountContext context) {
        return context.randomOrder() ? Optional.empty() : Optional.of(DiscountType.TIME_RANGE_10);
    }
}
