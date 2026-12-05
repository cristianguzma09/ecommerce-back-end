package com.ecommerce.order.dto;

import com.ecommerce.order.domain.Order;
import com.ecommerce.order.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(Long id, String customerUsername, OrderStatus status, boolean randomOrder,
                            BigDecimal subtotal, BigDecimal discountPercent, BigDecimal discountAmount,
                            BigDecimal total, LocalDateTime createdAt, List<OrderItemResponse> items,
                            List<String> appliedDiscounts) {

    public static OrderResponse from(Order o) {
        return new OrderResponse(o.getId(), o.getCustomerUsername(), o.getStatus(), o.isRandomOrder(),
                o.getSubtotal(), o.getDiscountPercent(), o.getDiscountAmount(), o.getTotal(), o.getOrderDate(),
                o.getItems().stream().map(OrderItemResponse::from).toList(), o.appliedDiscountList());
    }
}
