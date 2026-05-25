package com.rikkei.identity.service;

import com.rikkei.identity.dto.LoginRequest;
import com.rikkei.identity.dto.RegisterRequest;
import com.rikkei.identity.dto.TokenResponse;
import com.rikkei.identity.entity.RefreshToken;
import com.rikkei.identity.dto.UserResponse;
import com.rikkei.identity.entity.User;
import io.jsonwebtoken.Claims;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import com.rikkei.identity.repository.UserRepository;
import com.rikkei.identity.util.JwtUtil;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final TokenBlacklistService tokenBlacklistService;

    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already exists");
        }

        String hashedPassword = passwordEncoder.encode(request.password());
        User user = User.builder()
                .id(UUID.randomUUID())
                .username(request.username())
                .password(hashedPassword)
                .role(request.role())
                .build();
        User savedUser = userRepository.save(user);

        return UserResponse.from(savedUser);
    }

    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username()).orElse(null);

        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Bad credentials");
        }

        String accessToken = jwtUtil.generateAccessToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getId());
        return new TokenResponse(accessToken, refreshToken.getToken());
    }

    @Transactional
    public TokenResponse refreshToken(String requestToken) {
        RefreshToken oldRefreshToken = refreshTokenService.findByToken(requestToken);
        refreshTokenService.verifyExpiration(oldRefreshToken);
        refreshTokenService.delete(oldRefreshToken);

        User user = oldRefreshToken.getUser();
        String accessToken = jwtUtil.generateAccessToken(user);
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user.getId());

        return new TokenResponse(accessToken, newRefreshToken.getToken());
    }

    @Transactional
    public Map<String, String> logout(String authorizationHeader) {
        String token = jwtUtil.extractToken(authorizationHeader);
        Claims claims = jwtUtil.parseToken(token).getBody();

        String jti = claims.getId();
        if (jti == null || jti.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Token jti is missing");
        }

        Instant expiration = claims.getExpiration().toInstant();
        Duration ttl = Duration.between(Instant.now(), expiration);
        tokenBlacklistService.blacklistToken(jti, ttl);

        String username = claims.getSubject();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        refreshTokenService.deleteAllByUser(user);

        return Map.of("message", "Logged out successfully");
    }

    public TokenResponse generateTestToken(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        String accessToken = jwtUtil.generateAccessToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getId());
        return new TokenResponse(accessToken, refreshToken.getToken());
    }
}
