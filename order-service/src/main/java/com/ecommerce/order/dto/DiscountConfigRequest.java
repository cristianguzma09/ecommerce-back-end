package com.ecommerce.order.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record DiscountConfigRequest(@NotNull LocalDateTime startDate, @NotNull LocalDateTime endDate,
                                    @NotNull Boolean active,
                                    @Min(1) @Max(1000) Integer frequentCustomerMinOrders) {
}
