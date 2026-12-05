package com.ecommerce.order.repository;

import com.ecommerce.order.domain.Order;
import com.ecommerce.order.domain.OrderStatus;
import com.ecommerce.order.dto.TopCustomerResponse;
import com.ecommerce.order.dto.TopProductResponse;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @EntityGraph(attributePaths = "items")
    List<Order> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = "items")
    List<Order> findByCustomerUsernameOrderByIdDesc(String customerUsername);

    long countByCustomerUsernameAndStatus(String customerUsername, OrderStatus status);

    /** Top de productos mas vendidos (unidades) considerando solo ordenes no canceladas. */
    @Query("select new com.ecommerce.order.dto.TopProductResponse(i.productId, max(i.productName), "
            + "sum(i.quantity), sum(i.lineTotal)) "
            + "from OrderItem i where i.order.status = :status "
            + "group by i.productId order by sum(i.quantity) desc, sum(i.lineTotal) desc")
    List<TopProductResponse> topProducts(@Param("status") OrderStatus status, Pageable pageable);

    /** Top de clientes con mas ordenes (desempate por valor comprado). */
    @Query("select new com.ecommerce.order.dto.TopCustomerResponse(o.customerUsername, count(o), sum(o.total)) "
            + "from Order o where o.status = :status "
            + "group by o.customerUsername order by count(o) desc, sum(o.total) desc")
    List<TopCustomerResponse> topCustomers(@Param("status") OrderStatus status, Pageable pageable);
}
