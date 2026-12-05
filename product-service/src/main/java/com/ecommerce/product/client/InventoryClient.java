package com.ecommerce.product.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Cliente del inventory-service: mantiene sincronizado el registro de existencias de cada producto.
 */
@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(RestClient.Builder builder, @Value("${app.services.inventory-url}") String baseUrl) {
        this.restClient = builder.clone().baseUrl(baseUrl).build();
    }

    public void sync(Long productId, String productName, Integer initialQuantity) {
        restClient.post().uri("/internal/inventory/sync")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new SyncRequest(productId, productName, initialQuantity))
                .retrieve()
                .toBodilessEntity();
    }

    public record SyncRequest(Long productId, String productName, Integer initialQuantity) {
    }
}
