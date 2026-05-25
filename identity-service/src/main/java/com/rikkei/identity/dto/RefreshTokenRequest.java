package com.rikkei.identity.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshTokenRequest(
        @NotBlank(message = "must not be blank")
        String refreshToken
) {
}
