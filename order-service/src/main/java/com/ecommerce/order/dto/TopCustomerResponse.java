package com.ecommerce.order.dto;

import java.math.BigDecimal;

public record TopCustomerResponse(String username, Long ordersCount, BigDecimal totalSpent) {
}
