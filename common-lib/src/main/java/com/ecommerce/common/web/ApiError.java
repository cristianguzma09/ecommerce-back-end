package com.ecommerce.common.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * Formato estandar de error devuelto por todas las APIs.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(int status, String message, LocalDateTime timestamp, Map<String, String> errors) {

    public static ApiError of(int status, String message) {
        return new ApiError(status, message, LocalDateTime.now(), Map.of());
    }

    public static ApiError of(int status, String message, Map<String, String> errors) {
        return new ApiError(status, message, LocalDateTime.now(), Map.copyOf(errors));
    }
}
