package com.ecommerce.order.client;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Cliente REST del product-service. */
@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder, @Value("${app.services.product-url}") String baseUrl) {
        this.restClient = builder.clone().baseUrl(baseUrl).build();
    }

    public ProductDto getProduct(Long id) {
        return restClient.get().uri("/api/products/{id}", id).retrieve().body(ProductDto.class);
    }

    public List<ProductDto> getActiveProducts() {
        List<ProductDto> body = restClient.get().uri("/api/products?active=true").retrieve()
                .body(new ParameterizedTypeReference<List<ProductDto>>() { });
        return body == null ? List.of() : body;
    }

    public record ProductDto(Long id, String name, String category, BigDecimal price, boolean active) {
    }
}
