package com.ecommerce.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void businessExceptionKeepsStatusAndMessage() {
        ResponseEntity<ApiError> response = handler.handleBusiness(BusinessException.conflict("duplicado"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().message()).isEqualTo("duplicado");
        assertThat(response.getBody().status()).isEqualTo(409);
    }

    @Test
    void extractsMessageFromRemoteError() {
        assertThat(GlobalExceptionHandler.extractMessage("{\"status\":409,\"message\":\"Sin stock\"}"))
                .isEqualTo("Sin stock");
        assertThat(GlobalExceptionHandler.extractMessage("not json")).isNull();
        assertThat(GlobalExceptionHandler.extractMessage(null)).isNull();
    }
}
