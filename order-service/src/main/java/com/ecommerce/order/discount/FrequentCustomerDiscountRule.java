package com.ecommerce.order.discount;

import java.util.Optional;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** 5% adicional para clientes frecuentes. */
@Component
@Order(3)
public class FrequentCustomerDiscountRule implements DiscountRule {

    @Override
    public Optional<DiscountType> evaluate(DiscountContext context) {
        return context.frequentCustomer() ? Optional.of(DiscountType.FREQUENT_CUSTOMER_5) : Optional.empty();
    }
}
