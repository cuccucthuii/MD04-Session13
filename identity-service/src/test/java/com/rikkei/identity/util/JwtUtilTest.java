package com.rikkei.identity.util;

import static org.assertj.core.api.Assertions.assertThat;

import com.rikkei.identity.config.JwtProperties;
import com.rikkei.identity.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtUtilTest {

    @Test
    void shouldGenerateAccessTokenWithExpectedClaims() {
        JwtProperties jwtProperties = new JwtProperties(
                "vS6K5vH8N2zB4xR9mQ3pL1wT7yC5vH8N2zB4xR9mQ3pL1wT7yC5vH8N2z",
                900000,
                604800000
        );
        JwtUtil jwtUtil = new JwtUtil(jwtProperties);
        User user = User.builder()
                .id(UUID.randomUUID())
                .username("alice")
                .password("secret")
                .role("ADMIN")
                .build();

        String token = jwtUtil.generateAccessToken(user);

        SecretKey signingKey = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
        Claims claims = Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody();

        assertThat(claims.getSubject()).isEqualTo("alice");
        assertThat(claims.getId()).isNotBlank();
        assertThat(claims.get("roles", String.class)).isEqualTo("ADMIN");
        assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
    }
}
