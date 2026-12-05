package com.ecommerce.inventory.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.inventory.domain.Inventory;
import com.ecommerce.inventory.domain.InventoryMovement;
import com.ecommerce.inventory.domain.MovementType;
import com.ecommerce.inventory.dto.InventoryResponse;
import com.ecommerce.inventory.dto.StockItem;
import com.ecommerce.inventory.dto.StockOperationRequest;
import com.ecommerce.inventory.dto.SyncProductRequest;
import com.ecommerce.inventory.dto.UpdateStockRequest;
import com.ecommerce.inventory.repository.InventoryMovementRepository;
import com.ecommerce.inventory.repository.InventoryRepository;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock private InventoryRepository repository;
    @Mock private InventoryMovementRepository movementRepository;
    @Mock private AuditPublisher audit;

    private InventoryService service;

    @BeforeEach
    void setUp() {
        service = new InventoryService(repository, movementRepository, audit, Clock.systemDefaultZone());
    }

    private static Inventory inventory(Long id, int quantity) {
        Inventory i = new Inventory();
        i.setProductId(id);
        i.setProductName("Producto " + id);
        i.setQuantity(quantity);
        return i;
    }

    @Test
    @DisplayName("Descontar sin existencias suficientes responde 409 con el detalle")
    void decreaseWithoutStockFails() {
        when(repository.findById(1L)).thenReturn(Optional.of(inventory(1L, 2)));
        when(repository.decrease(1L, 5)).thenReturn(0);

        assertThatThrownBy(() -> service.decrease(new StockOperationRequest(List.of(new StockItem(1L, 5)), "orden #1")))
                .isInstanceOfSatisfying(BusinessException.class, ex -> {
                    assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(ex.getMessage()).contains("disponible: 2");
                });
        verify(movementRepository, never()).save(any());
    }

    @Test
    @DisplayName("Descontar registra un movimiento de salida por cada producto")
    void decreaseRegistersMovement() {
        when(repository.findById(1L)).thenReturn(Optional.of(inventory(1L, 10)), Optional.of(inventory(1L, 7)));
        when(repository.decrease(1L, 3)).thenReturn(1);

        List<InventoryResponse> result = service.decrease(
                new StockOperationRequest(List.of(new StockItem(1L, 3)), "orden #9"));

        assertThat(result).singleElement().extracting(InventoryResponse::quantity).isEqualTo(7);
        ArgumentCaptor<InventoryMovement> movement = ArgumentCaptor.forClass(InventoryMovement.class);
        verify(movementRepository).save(movement.capture());
        assertThat(movement.getValue().getType()).isEqualTo(MovementType.OUT);
        assertThat(movement.getValue().getReason()).isEqualTo("Venta orden #9");
    }

    @Test
    @DisplayName("El ajuste manual registra la diferencia como movimiento ADJUST")
    void manualAdjustment() {
        Inventory inv = inventory(1L, 10);
        when(repository.findById(1L)).thenReturn(Optional.of(inv));
        when(repository.saveAndFlush(inv)).thenReturn(inv);

        InventoryResponse response = service.updateStock(1L, new UpdateStockRequest(4, null));

        assertThat(response.quantity()).isEqualTo(4);
        ArgumentCaptor<InventoryMovement> movement = ArgumentCaptor.forClass(InventoryMovement.class);
        verify(movementRepository).save(movement.capture());
        assertThat(movement.getValue().getType()).isEqualTo(MovementType.ADJUST);
        assertThat(movement.getValue().getQuantity()).isEqualTo(-6);
    }

    @Test
    @DisplayName("Sync crea el inventario de un producto nuevo con su stock inicial")
    void syncCreatesInventory() {
        when(repository.findById(20L)).thenReturn(Optional.empty());
        when(repository.saveAndFlush(any(Inventory.class))).thenAnswer(inv -> inv.getArgument(0));

        InventoryResponse response = service.sync(new SyncProductRequest(20L, "Webcam", 7));

        assertThat(response.quantity()).isEqualTo(7);
        assertThat(response.productName()).isEqualTo("Webcam");
    }

    @Test
    @DisplayName("Sync de un producto existente solo actualiza el nombre")
    void syncRenamesExisting() {
        Inventory inv = inventory(3L, 15);
        when(repository.findById(3L)).thenReturn(Optional.of(inv));
        when(repository.save(inv)).thenReturn(inv);

        InventoryResponse response = service.sync(new SyncProductRequest(3L, "Nuevo nombre", 99));

        assertThat(response.quantity()).isEqualTo(15);
        assertThat(response.productName()).isEqualTo("Nuevo nombre");
    }
}
