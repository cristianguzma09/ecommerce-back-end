package com.ecommerce.product.web;

import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Reportes", description = "Reporte de productos activos")
@RestController
@RequestMapping("/api/reports")
public class ProductReportController {

    private final ProductService productService;

    public ProductReportController(ProductService productService) {
        this.productService = productService;
    }

    @Operation(summary = "Reporte: productos activos")
    @GetMapping("/active-products")
    public List<ProductResponse> activeProducts() {
        return productService.findActive();
    }
}
