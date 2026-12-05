package com.ecommerce.order.service;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.security.CurrentUser;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.order.client.InventoryClient;
import com.ecommerce.order.client.InventoryClient.StockDto;
import com.ecommerce.order.client.InventoryClient.StockItem;
import com.ecommerce.order.client.ProductClient;
import com.ecommerce.order.client.ProductClient.ProductDto;
import com.ecommerce.order.discount.DiscountCalculator;
import com.ecommerce.order.discount.DiscountContext;
import com.ecommerce.order.discount.DiscountResult;
import com.ecommerce.order.discount.DiscountType;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Registro, consulta y cancelacion de ordenes.
 *
 * <p>Flujo de creacion (saga simple): se guarda la orden, se descuentan existencias en el
 * inventory-service y, si la transaccion local falla despues de descontar, se ejecuta una
 * compensacion que reintegra las existencias.</p>
 */
@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final String ENTITY = "ORDER";
    static final int RANDOM_MAX_PRODUCTS = 3;
    static final int RANDOM_MAX_UNITS = 3;

    private final OrderRepository repository;
    private final ProductClient productClient;
    private final InventoryClient inventoryClient;
    private final DiscountCalculator discountCalculator;
    private final DiscountConfigService discountConfigService;
    private final AuditPublisher audit;
    private final Clock clock;
    private final RandomGenerator random;

    public OrderService(OrderRepository repository, ProductClient productClient, InventoryClient inventoryClient,
                        DiscountCalculator discountCalculator, DiscountConfigService discountConfigService,
                        AuditPublisher audit, Clock clock, RandomGenerator random) {
        this.repository = repository;
        this.productClient = productClient;
        this.inventoryClient = inventoryClient;
        this.discountCalculator = discountCalculator;
        this.discountConfigService = discountConfigService;
        this.audit = audit;
        this.clock = clock;
        this.random = random;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findForCurrentUser() {
        List<Order> orders = CurrentUser.isAdmin()
                ? repository.findAllByOrderByIdDesc()
                : repository.findByCustomerUsernameOrderByIdDesc(CurrentUser.username());
        return orders.stream().map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        return OrderResponse.from(getOwned(id));
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        Map<Long, Integer> quantities = new LinkedHashMap<>();
        for (OrderItemRequest item : request.items()) {
            quantities.merge(item.productId(), item.quantity(), Integer::sum);
        }
        List<OrderItem> items = new ArrayList<>();
        quantities.forEach((productId, qty) -> {
            ProductDto product = productClient.getProduct(productId);
            if (product == null || !product.active()) {
                throw BusinessException.badRequest("El producto " + productId + " no esta disponible");
            }
            items.add(buildItem(product, qty));
        });
        return placeOrder(items, false);
    }

    /**
     * Pedido aleatorio: selecciona entre 1 y 3 productos activos con existencias y entre 1 y 3
     * unidades de cada uno (sin superar lo disponible).
     */
    @Transactional
    public OrderResponse createRandom() {
        Map<Long, Integer> stock = inventoryClient.getStock().stream()
                .filter(s -> s.quantity() > 0)
                .collect(Collectors.toMap(StockDto::productId, StockDto::quantity));
        List<ProductDto> candidates = new ArrayList<>(productClient.getActiveProducts().stream()
                .filter(p -> stock.containsKey(p.id()))
                .toList());
        if (candidates.isEmpty()) {
            throw BusinessException.conflict("No hay productos disponibles para generar un pedido aleatorio");
        }
        int productCount = 1 + random.nextInt(Math.min(RANDOM_MAX_PRODUCTS, candidates.size()));
        List<OrderItem> items = new ArrayList<>();
        for (int i = 0; i < productCount; i++) {
            ProductDto product = candidates.remove(random.nextInt(candidates.size()));
            int maxUnits = Math.min(RANDOM_MAX_UNITS, stock.get(product.id()));
            items.add(buildItem(product, 1 + random.nextInt(maxUnits)));
        }
        return placeOrder(items, true);
    }

    @Transactional
    public OrderResponse cancel(Long id) {
        Order order = getOwned(id);
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw BusinessException.conflict("La orden ya esta cancelada");
        }
        order.setStatus(OrderStatus.CANCELLED);
        Order saved = repository.save(order);
        inventoryClient.increase(toStockItems(saved.getItems()), "cancelacion orden #" + id);
        audit.publish(ENTITY, id, "CANCEL", "Orden #" + id + " cancelada; existencias reintegradas");
        return OrderResponse.from(saved);
    }

    private OrderResponse placeOrder(List<OrderItem> items, boolean randomOrder) {
        String username = CurrentUser.username();
        LocalDateTime now = LocalDateTime.now(clock);
        DiscountConfig config = discountConfigService.current();
        boolean frequent = config != null
                && repository.countByCustomerUsernameAndStatus(username, OrderStatus.CREATED)
                    >= config.getFrequentCustomerMinOrders();
        DiscountResult discount = discountCalculator.calculate(config,
                new DiscountContext(now, randomOrder, frequent));

        Order order = new Order();
        order.setCustomerUsername(username);
        order.setStatus(OrderStatus.CREATED);
        order.setRandomOrder(randomOrder);
        order.setOrderDate(now);
        items.forEach(order::addItem);
        BigDecimal subtotal = items.stream().map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discountAmount = discount.amountFor(subtotal);
        order.setSubtotal(subtotal);
        order.setDiscountPercent(discount.percent());
        order.setDiscountAmount(discountAmount);
        order.setTotal(subtotal.subtract(discountAmount));
        order.setAppliedDiscounts(discount.applied().stream().map(DiscountType::name)
                .collect(Collectors.joining(",")));

        Order saved = repository.saveAndFlush(order);
        List<StockItem> stockItems = toStockItems(saved.getItems());
        inventoryClient.decrease(stockItems, "orden #" + saved.getId());
        registerCompensation(stockItems, saved.getId());

        audit.publish(ENTITY, saved.getId(), "CREATE", String.format(
                "Orden #%d %s subtotal=%s descuento=%s%% total=%s descuentos=%s", saved.getId(),
                randomOrder ? "aleatoria" : "normal", subtotal, discount.percent(), saved.getTotal(),
                discount.applied()));
        return OrderResponse.from(saved);
    }

    /** Si la transaccion local se revierte despues de descontar existencias, se reintegran. */
    private void registerCompensation(List<StockItem> stockItems, Long orderId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    log.warn("Compensando existencias de la orden #{} revertida", orderId);
                    try {
                        inventoryClient.increase(stockItems, "compensacion orden #" + orderId);
                    } catch (RuntimeException ex) {
                        log.error("Fallo la compensacion de inventario de la orden #{}", orderId, ex);
                    }
                }
            }
        });
    }

    private static OrderItem buildItem(ProductDto product, int quantity) {
        OrderItem item = new OrderItem();
        item.setProductId(product.id());
        item.setProductName(product.name());
        item.setQuantity(quantity);
        item.setUnitPrice(product.price());
        item.setLineTotal(product.price().multiply(BigDecimal.valueOf(quantity)));
        return item;
    }

    private static List<StockItem> toStockItems(List<OrderItem> items) {
        return items.stream().map(i -> new StockItem(i.getProductId(), i.getQuantity())).toList();
    }

    private Order getOwned(Long id) {
        Order order = repository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Orden no encontrada: " + id));
        if (!CurrentUser.isAdmin() && !order.getCustomerUsername().equals(CurrentUser.username())) {
            throw BusinessException.forbidden("No puede consultar ordenes de otro cliente");
        }
        return order;
    }
}
