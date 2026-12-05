package com.ecommerce.order.client;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Cliente REST del inventory-service. */
@Component
public class InventoryClient {

    private final RestClient restClient;

    public InventoryClient(RestClient.Builder builder, @Value("${app.services.inventory-url}") String baseUrl) {
        this.restClient = builder.clone().baseUrl(baseUrl).build();
    }

    public List<StockDto> getStock() {
        List<StockDto> body = restClient.get().uri("/api/inventory").retrieve()
                .body(new ParameterizedTypeReference<List<StockDto>>() { });
        return body == null ? List.of() : body;
    }

    public void decrease(List<StockItem> items, String reference) {
        post("/internal/inventory/decrease", items, reference);
    }

    public void increase(List<StockItem> items, String reference) {
        post("/internal/inventory/increase", items, reference);
    }

    private void post(String path, List<StockItem> items, String reference) {
        restClient.post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new StockOperation(items, reference))
                .retrieve()
                .toBodilessEntity();
    }

    public record StockDto(Long productId, String productName, int quantity) {
    }

    public record StockItem(Long productId, int quantity) {
    }

    public record StockOperation(List<StockItem> items, String reference) {
    }
}
