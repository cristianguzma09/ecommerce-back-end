package com.ecommerce.inventory.dto;

import com.ecommerce.inventory.domain.InventoryMovement;
import com.ecommerce.inventory.domain.MovementType;
import java.time.LocalDateTime;

public record MovementResponse(Long id, Long productId, MovementType type, int quantity, int resultingQuantity,
                               String reason, String username, LocalDateTime createdAt) {

    public static MovementResponse from(InventoryMovement m) {
        return new MovementResponse(m.getId(), m.getProductId(), m.getType(), m.getQuantity(),
                m.getResultingQuantity(), m.getReason(), m.getUsername(), m.getCreatedAt());
    }
}
