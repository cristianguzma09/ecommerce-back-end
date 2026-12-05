package com.ecommerce.product.repository;

import com.ecommerce.product.domain.Product;
import com.ecommerce.product.dto.ProductSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * Construye la consulta dinamica de busqueda de productos a partir de los criterios recibidos.
 * Todos los criterios son opcionales y se combinan con AND.
 */
public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> fromCriteria(ProductSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (hasText(c.name())) {
                predicates.add(cb.like(cb.lower(root.get("name")), "%" + c.name().toLowerCase(Locale.ROOT) + "%"));
            }
            if (hasText(c.category())) {
                predicates.add(cb.equal(cb.lower(root.get("category")), c.category().toLowerCase(Locale.ROOT)));
            }
            if (c.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), c.minPrice()));
            }
            if (c.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), c.maxPrice()));
            }
            if (c.active() != null) {
                predicates.add(cb.equal(root.get("active"), c.active()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
