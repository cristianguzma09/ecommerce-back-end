package com.ecommerce.product.service;

import com.ecommerce.common.audit.AuditPublisher;
import com.ecommerce.common.web.BusinessException;
import com.ecommerce.product.client.InventoryClient;
import com.ecommerce.product.domain.Product;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.dto.ProductSearchCriteria;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.product.repository.ProductSpecifications;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logica de negocio del catalogo de productos.
 */
@Service
public class ProductService {

    private static final String ENTITY = "PRODUCT";

    private final ProductRepository repository;
    private final InventoryClient inventoryClient;
    private final AuditPublisher audit;

    public ProductService(ProductRepository repository, InventoryClient inventoryClient, AuditPublisher audit) {
        this.repository = repository;
        this.inventoryClient = inventoryClient;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(ProductSearchCriteria criteria) {
        if (criteria.minPrice() != null && criteria.maxPrice() != null
                && criteria.minPrice().compareTo(criteria.maxPrice()) > 0) {
            throw BusinessException.badRequest("minPrice no puede ser mayor que maxPrice");
        }
        return repository.findAll(ProductSpecifications.fromCriteria(criteria), Sort.by("name"))
                .stream().map(ProductResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return ProductResponse.from(get(id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findActive() {
        return repository.findByActiveTrueOrderByNameAsc().stream().map(ProductResponse::from).toList();
    }

    /** Crea el producto y su registro de inventario; si el inventario falla se revierte la creacion. */
    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product();
        apply(product, request);
        Product saved = repository.saveAndFlush(product);
        int stock = request.initialStock() == null ? 0 : request.initialStock();
        inventoryClient.sync(saved.getId(), saved.getName(), stock);
        audit.publish(ENTITY, saved.getId(), "CREATE",
                "Producto '" + saved.getName() + "' precio " + saved.getPrice() + " stock inicial " + stock);
        return ProductResponse.from(saved);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = get(id);
        String oldName = product.getName();
        apply(product, request);
        Product saved = repository.save(product);
        if (!oldName.equals(saved.getName())) {
            inventoryClient.sync(saved.getId(), saved.getName(), null);
        }
        audit.publish(ENTITY, id, "UPDATE", "Producto '" + saved.getName() + "' actualizado");
        return ProductResponse.from(saved);
    }

    /** Borrado logico: el producto queda inactivo para conservar el historial de ordenes. */
    @Transactional
    public void delete(Long id) {
        Product product = get(id);
        product.setActive(false);
        repository.save(product);
        audit.publish(ENTITY, id, "DELETE", "Producto '" + product.getName() + "' desactivado");
    }

    private static void apply(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setDescription(request.description());
        product.setCategory(request.category().trim());
        product.setPrice(request.price());
        if (request.active() != null) {
            product.setActive(request.active());
        }
    }

    private Product get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("Producto no encontrado: " + id));
    }
}
