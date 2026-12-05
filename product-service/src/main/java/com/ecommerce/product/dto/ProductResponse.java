package com.ecommerce.product.dto;

import com.ecommerce.product.domain.Product;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(Long id, String name, String description, String category, BigDecimal price,
                              boolean active, LocalDateTime createdAt) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getName(), p.getDescription(), p.getCategory(), p.getPrice(),
                p.isActive(), p.getCreatedAt());
    }
}
