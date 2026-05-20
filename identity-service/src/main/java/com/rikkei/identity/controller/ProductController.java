package com.rikkei.identity.controller;

import com.rikkei.identity.dto.ProductResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    @GetMapping
    public List<ProductResponse> getProducts() {
        return List.of(
                new ProductResponse(1L, "Laptop"),
                new ProductResponse(2L, "Phone"),
                new ProductResponse(3L, "Tablet")
        );
    }
}
