package com.ecommerce.inventory.repository;

import com.ecommerce.inventory.domain.Inventory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

    List<Inventory> findAllByOrderByProductNameAsc();

    /**
     * Descuenta existencias de forma atomica: solo actualiza si hay cantidad suficiente.
     * Evita sobreventa ante pedidos concurrentes.
     *
     * @return 1 si se descontó, 0 si no hay existencias suficientes o no existe el producto
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Inventory i set i.quantity = i.quantity - :qty, i.version = i.version + 1 "
            + "where i.productId = :productId and i.quantity >= :qty")
    int decrease(@Param("productId") Long productId, @Param("qty") int qty);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Inventory i set i.quantity = i.quantity + :qty, i.version = i.version + 1 "
            + "where i.productId = :productId")
    int increase(@Param("productId") Long productId, @Param("qty") int qty);
}
