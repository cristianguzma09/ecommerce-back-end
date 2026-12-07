package com.ecommerce.order.service;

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
import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.client.InventoryClient.StockDto;
import com.ecommerce.order.client.InventoryClient.StockItem;
import com.ecommerce.order.client.ProductClient;
import com.ecommerce.order.client.ProductClient.ProductDto;
import com.ecommerce.order.discount.DiscountCalculator;
import com.ecommerce.order.discount.FrequentCustomerDiscountRule;
import com.ecommerce.order.discount.RandomOrderDiscountRule;
import com.ecommerce.order.discount.TimeRangeDiscountRule;
import com.ecommerce.order.domain.DiscountConfig;
import com.ecommerce.order.domain.Order;
import com.ecommerce.order.domain.OrderItem;
import com.ecommerce.order.domain.OrderStatus;
import com.ecommerce.order.dto.CreateOrderRequest;
import com.ecommerce.order.dto.OrderItemRequest;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.repository.OrderRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final ZoneId ZONE = ZoneId.of("America/Bogota");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 15, 12, 0);

    @Mock private OrderRepository repository;
    @Mock private ProductClient productClient;
    @Mock private InventoryClient inventoryClient;
    @Mock private DiscountConfigService discountConfigService;
    @Mock private AuditPublisher audit;
    @Mock private RandomGenerator random;

    private OrderService service;
    private DiscountConfig config;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW.atZone(ZONE).toInstant(), ZONE);
        DiscountCalculator calculator = new DiscountCalculator(List.of(new TimeRangeDiscountRule(),
                new RandomOrderDiscountRule(), new FrequentCustomerDiscountRule()));
        service = new OrderService(repository, productClient, inventoryClient, calculator, discountConfigService,
                audit, clock, random);
        config = new DiscountConfig();
        config.setStartDate(NOW.minusDays(1));
        config.setEndDate(NOW.plusDays(1));
        config.setActive(true);
        config.setFrequentCustomerMinOrders(3);
        loginAs("juan", "ROLE_CUSTOMER");
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private static void loginAs(String username, String role) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(username, null, role));
    }

    private void saveReturnsWithId() {
        when(repository.saveAndFlush(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(100L);
            return o;
        });
    }

    @Test
    @DisplayName("Crea la orden con 10% de descuento, agrupa productos repetidos y descuenta inventario")
    void createsOrderWithTimeRangeDiscount() {
        when(discountConfigService.current()).thenReturn(config);
        when(repository.countByCustomerUsernameAndStatus("juan", OrderStatus.CREATED)).thenReturn(0L);
        when(productClient.getProduct(1L)).thenReturn(new ProductDto(1L, "Mouse", "Tec", new BigDecimal("50000"), true));
        saveReturnsWithId();

        OrderResponse response = service.create(new CreateOrderRequest(List.of(
                new OrderItemRequest(1L, 1), new OrderItemRequest(1L, 1))));

        assertThat(response.customerUsername()).isEqualTo("juan");
        assertThat(response.items()).hasSize(1);
        assertThat(response.items().getFirst().quantity()).isEqualTo(2);
        assertThat(response.subtotal()).isEqualByComparingTo("100000");
        assertThat(response.discountPercent()).isEqualByComparingTo("10");
        assertThat(response.total()).isEqualByComparingTo("90000");
        assertThat(response.appliedDiscounts()).containsExactly("TIME_RANGE_10");
        verify(inventoryClient).decrease(List.of(new StockItem(1L, 2)), "orden #100");
        verify(audit).publish(eq("ORDER"), eq(100L), eq("CREATE"), anyString());
    }

    @Test
    @DisplayName("Cliente con el minimo de ordenes previas recibe 5% adicional")
    void frequentCustomerGetsExtraDiscount() {
        when(discountConfigService.current()).thenReturn(config);
        when(repository.countByCustomerUsernameAndStatus("juan", OrderStatus.CREATED)).thenReturn(3L);
        when(productClient.getProduct(1L)).thenReturn(new ProductDto(1L, "Mouse", "Tec", new BigDecimal("1000"), true));
        saveReturnsWithId();

        OrderResponse response = service.create(new CreateOrderRequest(List.of(new OrderItemRequest(1L, 1))));

        assertThat(response.discountPercent()).isEqualByComparingTo("15");
        assertThat(response.total()).isEqualByComparingTo("850");
        assertThat(response.appliedDiscounts()).containsExactly("TIME_RANGE_10", "FREQUENT_CUSTOMER_5");
    }

    @Test
    @DisplayName("Fuera del rango de tiempo la orden no tiene descuento")
    void noDiscountOutsideRange() {
        config.setStartDate(NOW.plusDays(1));
        config.setEndDate(NOW.plusDays(2));
        when(discountConfigService.current()).thenReturn(config);
        when(productClient.getProduct(1L)).thenReturn(new ProductDto(1L, "Mouse", "Tec", new BigDecimal("1000"), true));
        saveReturnsWithId();

        OrderResponse response = service.create(new CreateOrderRequest(List.of(new OrderItemRequest(1L, 2))));

        assertThat(response.discountPercent()).isZero();
        assertThat(response.total()).isEqualByComparingTo("2000");
        assertThat(response.appliedDiscounts()).isEmpty();
    }

    @Test
    @DisplayName("No permite ordenar productos inactivos")
    void rejectsInactiveProduct() {
        when(productClient.getProduct(5L)).thenReturn(new ProductDto(5L, "Tablet", "Tec", BigDecimal.TEN, false));

        assertThatThrownBy(() -> service.create(new CreateOrderRequest(List.of(new OrderItemRequest(5L, 1)))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("no esta disponible");
        verify(inventoryClient, never()).decrease(any(), any());
    }

    @Test
    @DisplayName("Pedido aleatorio: solo productos activos con existencias, sin superar el stock y con 50%")
    void randomOrderUsesAvailableProducts() {
        when(discountConfigService.current()).thenReturn(config);
        when(inventoryClient.getStock()).thenReturn(List.of(
                new StockDto(1L, "Mouse", 2), new StockDto(2L, "Teclado", 0), new StockDto(3L, "Monitor", 10)));
        when(productClient.getActiveProducts()).thenReturn(List.of(
                new ProductDto(1L, "Mouse", "Tec", new BigDecimal("100"), true),
                new ProductDto(2L, "Teclado", "Tec", new BigDecimal("200"), true)));
        // 1 producto; se elige el indice 0 (Mouse); unidades = 1 + nextInt(min(3, 2)) -> 1 + 1 = 2
        when(random.nextInt(1)).thenReturn(0);
        when(random.nextInt(2)).thenReturn(1);
        saveReturnsWithId();

        OrderResponse response = service.createRandom();

        assertThat(response.randomOrder()).isTrue();
        assertThat(response.items()).singleElement().satisfies(item -> {
            assertThat(item.productId()).isEqualTo(1L);
            assertThat(item.quantity()).isEqualTo(2);
        });
        assertThat(response.discountPercent()).isEqualByComparingTo("50");
        assertThat(response.total()).isEqualByComparingTo("100");
        assertThat(response.appliedDiscounts()).containsExactly("RANDOM_ORDER_50");
    }

    @Test
    @DisplayName("Dos pedidos aleatorios consecutivos son independientes: el segundo no arrastra items del primero")
    void consecutiveRandomOrdersAreIndependent() {
        when(discountConfigService.current()).thenReturn(config);
        when(inventoryClient.getStock()).thenReturn(List.of(
                new StockDto(1L, "Morral", 10), new StockDto(2L, "Lavadora", 10), new StockDto(3L, "Audifonos", 10)));
        when(productClient.getActiveProducts()).thenReturn(List.of(
                new ProductDto(1L, "Morral", "Acc", new BigDecimal("180000"), true),
                new ProductDto(2L, "Lavadora", "Hogar", new BigDecimal("1500000.22"), true),
                new ProductDto(3L, "Audifonos", "Audio", new BigDecimal("420000"), true)));
        saveReturnsWithId();

        // Manana: 1 producto (Morral) x2 -> subtotal 360000
        when(random.nextInt(3)).thenReturn(0, 0, 1, 1);
        OrderResponse morning = service.createRandom();
        // Tarde: 2 productos (Lavadora x2, Audifonos x2) -> subtotal 3840000.44
        when(random.nextInt(3)).thenReturn(1, 1, 1);
        when(random.nextInt(2)).thenReturn(1);
        OrderResponse afternoon = service.createRandom();

        assertThat(morning.items()).singleElement().satisfies(item -> {
            assertThat(item.productId()).isEqualTo(1L);
            assertThat(item.quantity()).isEqualTo(2);
        });
        assertThat(morning.subtotal()).isEqualByComparingTo("360000");

        assertThat(afternoon.items()).extracting(i -> i.productId()).containsExactly(2L, 3L);
        assertThat(afternoon.items()).allSatisfy(i -> assertThat(i.quantity()).isEqualTo(2));
        assertThat(afternoon.subtotal()).isEqualByComparingTo("3840000.44");
    }

    @Test
    @DisplayName("Pedido aleatorio sin productos disponibles responde conflicto")
    void randomOrderWithoutStockFails() {
        when(inventoryClient.getStock()).thenReturn(List.of(new StockDto(1L, "Mouse", 0)));
        when(productClient.getActiveProducts()).thenReturn(List.of(
                new ProductDto(1L, "Mouse", "Tec", BigDecimal.ONE, true)));

        assertThatThrownBy(() -> service.createRandom())
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    @DisplayName("Cancelar reintegra existencias y cambia el estado")
    void cancelRestoresStock() {
        Order order = orderOf("juan", OrderStatus.CREATED);
        when(repository.findById(7L)).thenReturn(Optional.of(order));
        when(repository.save(order)).thenReturn(order);

        OrderResponse response = service.cancel(7L);

        assertThat(response.status()).isEqualTo(OrderStatus.CANCELLED);
        ArgumentCaptor<List<StockItem>> items = ArgumentCaptor.captor();
        verify(inventoryClient).increase(items.capture(), eq("cancelacion orden #7"));
        assertThat(items.getValue()).containsExactly(new StockItem(1L, 2));
    }

    @Test
    @DisplayName("No se puede cancelar dos veces la misma orden")
    void cannotCancelTwice() {
        when(repository.findById(7L)).thenReturn(Optional.of(orderOf("juan", OrderStatus.CANCELLED)));

        assertThatThrownBy(() -> service.cancel(7L)).isInstanceOf(BusinessException.class)
                .hasMessageContaining("ya esta cancelada");
    }

    @Test
    @DisplayName("Un cliente no puede ver ordenes de otro cliente; el administrador si")
    void customersOnlySeeTheirOwnOrders() {
        when(repository.findById(7L)).thenReturn(Optional.of(orderOf("maria", OrderStatus.CREATED)));

        assertThatThrownBy(() -> service.findById(7L))
                .isInstanceOfSatisfying(BusinessException.class,
                        ex -> assertThat(ex.getStatus()).isEqualTo(HttpStatus.FORBIDDEN));

        loginAs("admin", "ROLE_ADMIN");
        assertThat(service.findById(7L).customerUsername()).isEqualTo("maria");
    }

    private static Order orderOf(String username, OrderStatus status) {
        Order order = new Order();
        order.setId(7L);
        order.setCustomerUsername(username);
        order.setStatus(status);
        order.setOrderDate(NOW);
        order.setSubtotal(new BigDecimal("200"));
        order.setDiscountPercent(BigDecimal.ZERO);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setTotal(new BigDecimal("200"));
        OrderItem item = new OrderItem();
        item.setProductId(1L);
        item.setProductName("Mouse");
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("100"));
        item.setLineTotal(new BigDecimal("200"));
        order.addItem(item);
        return order;
    }
}
