package com.ecommerce.order.service;

import com.ecommerce.order.domain.OrderStatus;
import com.ecommerce.order.dto.TopCustomerResponse;
import com.ecommerce.order.dto.TopProductResponse;
import com.ecommerce.order.repository.OrderRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reportes de ventas: top 5 de productos y top 5 de clientes frecuentes. */
@Service
public class ReportService {

    static final int TOP_LIMIT = 5;

    private final OrderRepository repository;

    public ReportService(OrderRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<TopProductResponse> topProducts() {
        return repository.topProducts(OrderStatus.CREATED, PageRequest.of(0, TOP_LIMIT));
    }

    @Transactional(readOnly = true)
    public List<TopCustomerResponse> topCustomers() {
        return repository.topCustomers(OrderStatus.CREATED, PageRequest.of(0, TOP_LIMIT));
    }
}
