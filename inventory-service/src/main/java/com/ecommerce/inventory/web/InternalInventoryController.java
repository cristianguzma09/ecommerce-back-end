package com.ecommerce.inventory.web;

import com.ecommerce.inventory.dto.InventoryResponse;
import com.ecommerce.inventory.dto.StockOperationRequest;
import com.ecommerce.inventory.dto.SyncProductRequest;
import com.ecommerce.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de uso interno entre microservicios. El API Gateway no los expone (solo enruta /api/**).
 */
@Hidden
@RestController
@RequestMapping("/internal/inventory")
public class InternalInventoryController {

    private final InventoryService inventoryService;

    public InternalInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/sync")
    public InventoryResponse sync(@Valid @RequestBody SyncProductRequest request) {
        return inventoryService.sync(request);
    }

    @PostMapping("/decrease")
    public List<InventoryResponse> decrease(@Valid @RequestBody StockOperationRequest request) {
        return inventoryService.decrease(request);
    }

    @PostMapping("/increase")
    public List<InventoryResponse> increase(@Valid @RequestBody StockOperationRequest request) {
        return inventoryService.increase(request);
    }
}
