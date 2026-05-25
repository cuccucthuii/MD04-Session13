package com.rikkei.product.service;

import com.rikkei.product.dto.ProductResponse;
import jakarta.annotation.PostConstruct;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductCatalogService {

    private final Map<Long, ProductResponse> products = new ConcurrentHashMap<>();

    @PostConstruct
    void initProducts() {
        resetCatalog();
    }

    public void resetCatalog() {
        products.clear();
        products.put(1L, new ProductResponse(1L, "Laptop", new BigDecimal("1500.00")));
        products.put(2L, new ProductResponse(2L, "Keyboard", new BigDecimal("80.00")));
        products.put(3L, new ProductResponse(3L, "Mouse", new BigDecimal("35.50")));
    }

    public List<ProductResponse> findAll() {
        return products.values().stream()
                .sorted((left, right) -> Long.compare(left.id(), right.id()))
                .toList();
    }

    public void deleteById(Long id) {
        ProductResponse removedProduct = products.remove(id);
        if (removedProduct == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found");
        }
    }
}
