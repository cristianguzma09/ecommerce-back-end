package com.ecommerce.order.web;

import com.ecommerce.order.dto.CreateOrderRequest;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Ordenes", description = "Registro y consulta de ordenes con descuentos")
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(summary = "Listar ordenes (ADMIN: todas, CUSTOMER: las propias)")
    @GetMapping
    public List<OrderResponse> findAll() {
        return orderService.findForCurrentUser();
    }

    @Operation(summary = "Consultar una orden")
    @GetMapping("/{id}")
    public OrderResponse findById(@PathVariable Long id) {
        return orderService.findById(id);
    }

    @Operation(summary = "Crear orden (aplica descuentos si esta dentro del rango parametrizado)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody CreateOrderRequest request) {
        return orderService.create(request);
    }

    @Operation(summary = "Pedido aleatorio (50% de descuento dentro del rango parametrizado)")
    @PostMapping("/random")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createRandom() {
        return orderService.createRandom();
    }

    @Operation(summary = "Cancelar orden y reintegrar existencias")
    @PatchMapping("/{id}/cancel")
    public OrderResponse cancel(@PathVariable Long id) {
        return orderService.cancel(id);
    }
}
