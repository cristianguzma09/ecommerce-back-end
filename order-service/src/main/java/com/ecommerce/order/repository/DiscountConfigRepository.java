package com.ecommerce.order.repository;

import com.ecommerce.order.domain.DiscountConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DiscountConfigRepository extends JpaRepository<DiscountConfig, Long> {
}
