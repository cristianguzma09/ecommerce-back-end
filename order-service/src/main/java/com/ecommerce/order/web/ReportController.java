package com.ecommerce.order.web;

import com.ecommerce.order.dto.TopCustomerResponse;
import com.ecommerce.order.dto.TopProductResponse;
import com.ecommerce.order.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Reportes", description = "Reportes de ventas")
@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasRole('ADMIN')")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary = "Reporte: top 5 de productos mas vendidos")
    @GetMapping("/top-products")
    public List<TopProductResponse> topProducts() {
        return reportService.topProducts();
    }

    @Operation(summary = "Reporte: top 5 de clientes frecuentes")
    @GetMapping("/top-customers")
    public List<TopCustomerResponse> topCustomers() {
        return reportService.topCustomers();
    }
}
