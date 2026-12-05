package com.ecommerce.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/** Alta o renombre de un producto en el inventario (invocado por product-service). */
public record SyncProductRequest(@NotNull Long productId, @NotBlank String productName,
                                 @PositiveOrZero Integer initialQuantity) {
}
