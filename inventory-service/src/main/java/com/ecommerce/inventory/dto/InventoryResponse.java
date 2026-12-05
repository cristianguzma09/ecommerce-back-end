package com.ecommerce.inventory.dto;

import com.ecommerce.inventory.domain.Inventory;
import java.time.LocalDateTime;

public record InventoryResponse(Long productId, String productName, int quantity, LocalDateTime updatedAt) {

    public static InventoryResponse from(Inventory i) {
        return new InventoryResponse(i.getProductId(), i.getProductName(), i.getQuantity(),
                i.getUpdatedAt() != null ? i.getUpdatedAt() : i.getCreatedAt());
    }
}
