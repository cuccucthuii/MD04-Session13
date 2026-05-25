package com.rikkei.identity.controller;

import com.rikkei.identity.dto.LoginRequest;
import com.rikkei.identity.dto.RefreshTokenRequest;
import com.rikkei.identity.dto.RegisterRequest;
import com.rikkei.identity.dto.TokenResponse;
import com.rikkei.identity.dto.UserResponse;
import com.rikkei.identity.service.AuthService;
import jakarta.validation.Valid;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public TokenResponse refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refreshToken(request.refreshToken());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorizationHeader) {
        return authService.logout(authorizationHeader);
    }

    @GetMapping("/test-token")
    public TokenResponse testToken(@RequestParam String username) {
        return authService.generateTestToken(username);
    }
}
