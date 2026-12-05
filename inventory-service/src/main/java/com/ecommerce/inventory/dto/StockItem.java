package com.ecommerce.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record StockItem(@NotNull Long productId, @NotNull @Positive Integer quantity) {
}
