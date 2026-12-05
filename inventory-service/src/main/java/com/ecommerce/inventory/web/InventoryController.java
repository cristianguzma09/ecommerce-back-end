package com.ecommerce.inventory.web;

import com.ecommerce.inventory.dto.InventoryResponse;
import com.ecommerce.inventory.dto.MovementResponse;
import com.ecommerce.inventory.dto.UpdateStockRequest;
import com.ecommerce.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Inventario", description = "Consulta y ajuste de existencias")
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @Operation(summary = "Listar existencias de todos los productos")
    @GetMapping
    public List<InventoryResponse> findAll() {
        return inventoryService.findAll();
    }

    @Operation(summary = "Existencias de un producto")
    @GetMapping("/{productId}")
    public InventoryResponse findOne(@PathVariable Long productId) {
        return inventoryService.findByProductId(productId);
    }

    @Operation(summary = "Ajustar existencias (fija la cantidad disponible)")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{productId}")
    public InventoryResponse update(@PathVariable Long productId, @Valid @RequestBody UpdateStockRequest request) {
        return inventoryService.updateStock(productId, request);
    }

    @Operation(summary = "Kardex: movimientos de un producto")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{productId}/movements")
    public List<MovementResponse> movements(@PathVariable Long productId) {
        return inventoryService.movements(productId);
    }
}
