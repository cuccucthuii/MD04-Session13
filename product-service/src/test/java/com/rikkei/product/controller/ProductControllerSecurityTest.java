package com.rikkei.product.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import com.rikkei.product.service.ProductCatalogService;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProductControllerSecurityTest {

    private static final String SECRET = "vS6K5vH8N2zB4xR9mQ3pL1wT7yC5vH8N2zB4xR9mQ3pL1wT7yC5vH8N2z";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductCatalogService productCatalogService;

    @BeforeEach
    void setUp() {
        productCatalogService.resetCatalog();
    }

    @Test
    void shouldAllowAuthenticatedUserToGetProducts() throws Exception {
        mockMvc.perform(get("/api/products")
                        .header("Authorization", "Bearer " + generateToken("user01", "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Laptop"));
    }

    @Test
    void shouldRejectDeleteForUserRole() throws Exception {
        mockMvc.perform(delete("/api/products/1")
                        .header("Authorization", "Bearer " + generateToken("user01", "USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldAllowDeleteForAdminRole() throws Exception {
        mockMvc.perform(delete("/api/products/1")
                        .header("Authorization", "Bearer " + generateToken("admin01", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Deleted product with id 1"));
    }

    private String generateToken(String username, String role) {
        SecretKey signingKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Date now = new Date();

        return Jwts.builder()
                .setSubject(username)
                .claim("roles", role)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + 900_000))
                .signWith(signingKey)
                .compact();
    }
}
