package com.ecommerce.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Ajuste manual de existencias: fija la cantidad disponible. */
public record UpdateStockRequest(@NotNull @PositiveOrZero Integer quantity, @Size(max = 200) String reason) {
}
