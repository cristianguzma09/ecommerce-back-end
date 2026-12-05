package com.ecommerce.order.dto;

import com.ecommerce.order.domain.OrderItem;
import java.math.BigDecimal;

public record OrderItemResponse(Long productId, String productName, int quantity, BigDecimal unitPrice,
                                BigDecimal lineTotal) {

    public static OrderItemResponse from(OrderItem i) {
        return new OrderItemResponse(i.getProductId(), i.getProductName(), i.getQuantity(), i.getUnitPrice(),
                i.getLineTotal());
    }
}
