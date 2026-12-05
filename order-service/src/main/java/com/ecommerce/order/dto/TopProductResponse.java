package com.ecommerce.order.dto;

import java.math.BigDecimal;

public record TopProductResponse(Long productId, String productName, Long totalQuantity, BigDecimal totalSales) {
}
