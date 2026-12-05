package com.ecommerce.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.product.client.InventoryClient;
import com.ecommerce.product.domain.Product;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.dto.ProductSearchCriteria;
import com.ecommerce.product.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository repository;
    @Mock private InventoryClient inventoryClient;
    @Mock private AuditPublisher audit;

    private ProductService service;

    @BeforeEach
    void setUp() {
        service = new ProductService(repository, inventoryClient, audit);
    }

    private static Product product(Long id, String name) {
        Product p = new Product();
        p.setId(id);
        p.setName(name);
        p.setCategory("Tecnologia");
        p.setPrice(new BigDecimal("1000"));
        p.setActive(true);
        return p;
    }

    @Test
    @DisplayName("Crear un producto crea su inventario con el stock inicial y queda auditado")
    void createSyncsInventory() {
        when(repository.saveAndFlush(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(20L);
            return p;
        });

        ProductResponse response = service.create(
                new ProductRequest(" Webcam ", "HD", "Tecnologia", new BigDecimal("150000"), null, 7));

        assertThat(response.name()).isEqualTo("Webcam");
        assertThat(response.active()).isTrue();
        verify(inventoryClient).sync(20L, "Webcam", 7);
        verify(audit).publish(eq("PRODUCT"), eq(20L), eq("CREATE"), anyString());
    }

    @Test
    @DisplayName("Si el inventario falla, la creacion del producto falla (y se revierte la transaccion)")
    void createFailsWhenInventoryFails() {
        when(repository.saveAndFlush(any(Product.class))).thenAnswer(inv -> inv.getArgument(0));
        org.mockito.Mockito.doThrow(new IllegalStateException("inventory down"))
                .when(inventoryClient).sync(any(), any(), any());

        assertThatThrownBy(() -> service.create(
                new ProductRequest("Webcam", null, "Tecnologia", BigDecimal.TEN, true, null)))
                .isInstanceOf(IllegalStateException.class);
        verify(audit, never()).publish(any(), any(), any(), any());
    }

    @Test
    @DisplayName("Al renombrar un producto se sincroniza el nombre en el inventario")
    void updateRenamesInventory() {
        Product existing = product(3L, "Teclado");
        when(repository.findById(3L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        service.update(3L, new ProductRequest("Teclado RGB", null, "Tecnologia", BigDecimal.TEN, true, null));

        verify(inventoryClient).sync(3L, "Teclado RGB", null);
    }

    @Test
    @DisplayName("Si el nombre no cambia no se llama al inventario")
    void updateWithoutRenameDoesNotSync() {
        Product existing = product(3L, "Teclado");
        when(repository.findById(3L)).thenReturn(Optional.of(existing));
        when(repository.save(existing)).thenReturn(existing);

        service.update(3L, new ProductRequest("Teclado", null, "Tecnologia", new BigDecimal("5"), false, null));

        verify(inventoryClient, never()).sync(any(), any(), any());
        assertThat(existing.isActive()).isFalse();
    }

    @Test
    @DisplayName("Eliminar es un borrado logico")
    void deleteDeactivates() {
        Product existing = product(3L, "Teclado");
        when(repository.findById(3L)).thenReturn(Optional.of(existing));

        service.delete(3L);

        assertThat(existing.isActive()).isFalse();
        verify(repository).save(existing);
        verify(repository, never()).delete(any(Product.class));
    }

    @Test
    @DisplayName("La busqueda rechaza un rango de precios invertido")
    void searchRejectsInvertedPriceRange() {
        assertThatThrownBy(() -> service.search(new ProductSearchCriteria(null, null, BigDecimal.TEN,
                BigDecimal.ONE, null))).isInstanceOf(BusinessException.class);
        verify(repository, never()).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    @DisplayName("Consultar un producto inexistente responde 404")
    void findUnknownProduct() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L)).hasMessageContaining("no encontrado");
    }
}
