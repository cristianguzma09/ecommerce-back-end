package com.ecommerce.inventory.service;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.security.CurrentUser;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.inventory.domain.Inventory;
import com.ecommerce.inventory.domain.InventoryMovement;
import com.ecommerce.inventory.domain.MovementType;
import com.ecommerce.inventory.dto.InventoryResponse;
import com.ecommerce.inventory.dto.MovementResponse;
import com.ecommerce.inventory.dto.StockItem;
import com.ecommerce.inventory.dto.StockOperationRequest;
import com.ecommerce.inventory.dto.SyncProductRequest;
import com.ecommerce.inventory.dto.UpdateStockRequest;
import com.ecommerce.inventory.repository.InventoryMovementRepository;
import com.ecommerce.inventory.repository.InventoryRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestion de existencias con registro de movimientos (kardex).
 */
@Service
public class InventoryService {

    private static final String ENTITY = "INVENTORY";

    private final InventoryRepository repository;
    private final InventoryMovementRepository movementRepository;
    private final AuditPublisher audit;
    private final Clock clock;

    public InventoryService(InventoryRepository repository, InventoryMovementRepository movementRepository,
                            AuditPublisher audit, Clock clock) {
        this.repository = repository;
        this.movementRepository = movementRepository;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<InventoryResponse> findAll() {
        return repository.findAllByOrderByProductNameAsc().stream().map(InventoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public InventoryResponse findByProductId(Long productId) {
        return InventoryResponse.from(get(productId));
    }

    @Transactional(readOnly = true)
    public List<MovementResponse> movements(Long productId) {
        get(productId);
        return movementRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(MovementResponse::from).toList();
    }

    /** Ajuste manual: fija la cantidad disponible y registra la diferencia como movimiento. */
    @Transactional
    public InventoryResponse updateStock(Long productId, UpdateStockRequest request) {
        Inventory inventory = get(productId);
        int previous = inventory.getQuantity();
        inventory.setQuantity(request.quantity());
        Inventory saved = repository.saveAndFlush(inventory);
        String reason = request.reason() == null || request.reason().isBlank() ? "Ajuste manual" : request.reason();
        registerMovement(productId, MovementType.ADJUST, request.quantity() - previous, saved.getQuantity(), reason);
        audit.publish(ENTITY, productId, "UPDATE",
                "Existencias de '" + saved.getProductName() + "': " + previous + " -> " + saved.getQuantity());
        return InventoryResponse.from(saved);
    }

    /** Crea el registro de inventario de un producto nuevo o actualiza su nombre. */
    @Transactional
    public InventoryResponse sync(SyncProductRequest request) {
        Inventory inventory = repository.findById(request.productId()).orElse(null);
        if (inventory == null) {
            inventory = new Inventory();
            inventory.setProductId(request.productId());
            inventory.setProductName(request.productName());
            int initial = request.initialQuantity() == null ? 0 : request.initialQuantity();
            inventory.setQuantity(initial);
            Inventory saved = repository.saveAndFlush(inventory);
            registerMovement(request.productId(), MovementType.IN, initial, initial, "Stock inicial");
            audit.publish(ENTITY, request.productId(), "CREATE",
                    "Inventario creado para '" + request.productName() + "' con " + initial + " unidades");
            return InventoryResponse.from(saved);
        }
        inventory.setProductName(request.productName());
        return InventoryResponse.from(repository.save(inventory));
    }

    /**
     * Descuenta existencias para todos los items. Si alguno no tiene existencias suficientes
     * se lanza un error 409 y la transaccion revierte los descuentos ya aplicados.
     */
    @Transactional
    public List<InventoryResponse> decrease(StockOperationRequest request) {
        for (StockItem item : request.items()) {
            Inventory inventory = get(item.productId());
            if (repository.decrease(item.productId(), item.quantity()) == 0) {
                throw BusinessException.conflict("Existencias insuficientes para '" + inventory.getProductName()
                        + "' (disponible: " + inventory.getQuantity() + ", solicitado: " + item.quantity() + ")");
            }
        }
        return afterOperation(request, MovementType.OUT, "Venta");
    }

    /** Reintegra existencias (p. ej. al cancelar una orden). */
    @Transactional
    public List<InventoryResponse> increase(StockOperationRequest request) {
        for (StockItem item : request.items()) {
            get(item.productId());
            repository.increase(item.productId(), item.quantity());
        }
        return afterOperation(request, MovementType.IN, "Reintegro");
    }

    private List<InventoryResponse> afterOperation(StockOperationRequest request, MovementType type, String label) {
        String reason = request.reference() == null ? label : label + " " + request.reference();
        return request.items().stream().map(item -> {
            Inventory updated = get(item.productId());
            registerMovement(item.productId(), type, item.quantity(), updated.getQuantity(), reason);
            return InventoryResponse.from(updated);
        }).toList();
    }

    private void registerMovement(Long productId, MovementType type, int quantity, int resulting, String reason) {
        InventoryMovement movement = new InventoryMovement();
        movement.setProductId(productId);
        movement.setType(type);
        movement.setQuantity(quantity);
        movement.setResultingQuantity(resulting);
        movement.setReason(reason);
        movement.setUsername(CurrentUser.username());
        movement.setCreatedAt(LocalDateTime.now(clock));
        movementRepository.save(movement);
    }

    private Inventory get(Long productId) {
        return repository.findById(productId)
                .orElseThrow(() -> BusinessException.notFound("No existe inventario para el producto " + productId));
    }
}
