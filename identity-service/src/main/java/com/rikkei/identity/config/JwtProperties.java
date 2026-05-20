package com.rikkei.identity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties
public record JwtProperties(
        String jwtSecret,
        long jwtExpiration
) {
}
