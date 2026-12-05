package com.ecommerce.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

/** Operacion de descuento / reintegro de existencias para varios productos (todo o nada). */
public record StockOperationRequest(@NotEmpty List<@Valid StockItem> items, String reference) {
}
