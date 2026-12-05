package com.ecommerce.product.dto;

import java.math.BigDecimal;

/** Criterios opcionales de busqueda de productos. */
public record ProductSearchCriteria(String name, String category, BigDecimal minPrice, BigDecimal maxPrice,
                                    Boolean active) {
}
