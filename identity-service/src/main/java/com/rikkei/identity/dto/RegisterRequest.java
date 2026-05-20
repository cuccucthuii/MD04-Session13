package com.rikkei.identity.dto;

import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
        @NotBlank(message = "must not be blank")
        String username,
        @NotBlank(message = "must not be blank")
        String password,
        @NotBlank(message = "must not be blank")
        String role
) {
}
