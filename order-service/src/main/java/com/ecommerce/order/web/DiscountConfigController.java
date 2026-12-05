package com.ecommerce.order.web;

import com.ecommerce.order.dto.DiscountConfigRequest;
import com.ecommerce.order.dto.DiscountConfigResponse;
import com.ecommerce.order.service.DiscountConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Descuentos", description = "Parametrizacion del rango de tiempo de descuentos")
@RestController
@RequestMapping("/api/discounts/config")
public class DiscountConfigController {

    private final DiscountConfigService service;

    public DiscountConfigController(DiscountConfigService service) {
        this.service = service;
    }

    @Operation(summary = "Consultar configuracion de descuentos")
    @GetMapping
    public DiscountConfigResponse get() {
        return service.get();
    }

    @Operation(summary = "Actualizar rango de tiempo de descuentos")
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping
    public DiscountConfigResponse update(@Valid @RequestBody DiscountConfigRequest request) {
        return service.update(request);
    }
}
