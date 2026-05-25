package com.rikkei.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class JwtAuthenticationFilterTest {

    private static final String SECRET = "vS6K5vH8N2zB4xR9mQ3pL1wT7yC5vH8N2zB4xR9mQ3pL1wT7yC5vH8N2z";
    private static final AtomicReference<String> FORWARDED_ROLE = new AtomicReference<>();
    private static final HttpServer COURSE_SERVICE_STUB = createCourseServiceStub();

    @Autowired
    private WebTestClient webTestClient;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("app.services.course-service-url", () -> "http://localhost:" + COURSE_SERVICE_STUB.getAddress().getPort());
        registry.add("app.jwt.secret", () -> SECRET);
    }

    @AfterAll
    static void tearDown() {
        COURSE_SERVICE_STUB.stop(0);
    }

    @Test
    void shouldReturnUnauthorizedWhenAccessTokenIsMissing() {
        webTestClient.get()
                .uri("/api/courses/test")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void shouldReturnUnauthorizedWhenAccessTokenIsExpired() {
        webTestClient.get()
                .uri("/api/courses/test")
                .header("Authorization", "Bearer " + generateToken("alice", "INSTRUCTOR", Instant.now().minusSeconds(60)))
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void shouldForwardUserRoleHeaderWhenTokenIsValid() {
        webTestClient.get()
                .uri("/api/courses/test")
                .header("Authorization", "Bearer " + generateToken("alice", "INSTRUCTOR", Instant.now().plusSeconds(300)))
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> assertThat(body).isEqualTo("INSTRUCTOR"));

        assertThat(FORWARDED_ROLE.get()).isEqualTo("INSTRUCTOR");
    }

    private static HttpServer createCourseServiceStub() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
            server.createContext("/api/courses/test", exchange -> {
                String forwardedRole = exchange.getRequestHeaders().getFirst("X-User-Role");
                FORWARDED_ROLE.set(forwardedRole);
                byte[] response = (forwardedRole == null ? "" : forwardedRole).getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, response.length);
                exchange.getResponseBody().write(response);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to start course service stub", ex);
        }
    }

    private String generateToken(String username, String role, Instant expiration) {
        SecretKey signingKey = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Date now = new Date();

        return Jwts.builder()
                .setSubject(username)
                .claim("role", role)
                .setIssuedAt(now)
                .setExpiration(Date.from(expiration))
                .signWith(signingKey)
                .compact();
    }
}
