package com.rikkei.product.controller;

import com.rikkei.product.dto.ProductResponse;
import com.rikkei.product.service.ProductCatalogService;
import java.util.List;
import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductCatalogService productCatalogService;

    public ProductController(ProductCatalogService productCatalogService) {
        this.productCatalogService = productCatalogService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<ProductResponse> getProducts() {
        return productCatalogService.findAll();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, String> deleteProduct(@PathVariable Long id) {
        productCatalogService.deleteById(id);
        return Map.of("message", "Deleted product with id " + id);
    }
}
