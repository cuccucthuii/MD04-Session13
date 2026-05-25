package com.rikkei.identity.dto;

public record TokenResponse(
        String accessToken,
        String refreshToken
) {
}
