package com.rikkei.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.rikkei.identity.dto.TokenResponse;
import com.rikkei.identity.entity.RefreshToken;
import com.rikkei.identity.entity.User;
import com.rikkei.identity.repository.UserRepository;
import com.rikkei.identity.util.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtUtil jwtUtil = mock(JwtUtil.class);
    private final RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
    private final TokenBlacklistService tokenBlacklistService = mock(TokenBlacklistService.class);

    private final AuthService authService = new AuthService(
            userRepository,
            passwordEncoder,
            jwtUtil,
            refreshTokenService,
            tokenBlacklistService
    );

    @Test
    void shouldRotateRefreshToken() {
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .username("alice")
                .password("secret")
                .role("ADMIN")
                .build();
        RefreshToken oldRefreshToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .token("refresh-token-r1")
                .expiryDate(Instant.now().plusSeconds(300))
                .user(user)
                .build();
        RefreshToken newRefreshToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .token("refresh-token-r2")
                .expiryDate(Instant.now().plusSeconds(600))
                .user(user)
                .build();

        when(refreshTokenService.findByToken("refresh-token-r1")).thenReturn(oldRefreshToken);
        when(refreshTokenService.verifyExpiration(oldRefreshToken)).thenReturn(oldRefreshToken);
        when(jwtUtil.generateAccessToken(user)).thenReturn("access-token-b");
        when(refreshTokenService.createRefreshToken(userId)).thenReturn(newRefreshToken);

        TokenResponse response = authService.refreshToken("refresh-token-r1");

        assertThat(response.accessToken()).isEqualTo("access-token-b");
        assertThat(response.refreshToken()).isEqualTo("refresh-token-r2");

        InOrder inOrder = inOrder(refreshTokenService, jwtUtil);
        inOrder.verify(refreshTokenService).findByToken("refresh-token-r1");
        inOrder.verify(refreshTokenService).verifyExpiration(oldRefreshToken);
        inOrder.verify(refreshTokenService).delete(oldRefreshToken);
        inOrder.verify(jwtUtil).generateAccessToken(user);
        inOrder.verify(refreshTokenService).createRefreshToken(userId);
        verifyNoInteractions(userRepository, passwordEncoder, tokenBlacklistService);
    }

    @Test
    void shouldBlacklistAccessTokenAndDeleteRefreshTokensOnLogout() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .username("alice")
                .password("secret")
                .role("ADMIN")
                .build();
        Claims claims = mock(Claims.class);
        @SuppressWarnings("unchecked")
        Jws<Claims> jws = (Jws<Claims>) mock(Jws.class);
        Instant expiration = Instant.now().plusSeconds(120);

        when(jwtUtil.extractToken("Bearer access-token")).thenReturn("access-token");
        when(jwtUtil.parseToken("access-token")).thenReturn(jws);
        when(jws.getBody()).thenReturn(claims);
        when(claims.getId()).thenReturn("jti-123");
        when(claims.getExpiration()).thenReturn(java.util.Date.from(expiration));
        when(claims.getSubject()).thenReturn("alice");
        when(userRepository.findByUsername("alice")).thenReturn(java.util.Optional.of(user));

        assertThat(authService.logout("Bearer access-token"))
                .containsEntry("message", "Logged out successfully");

        verify(tokenBlacklistService).blacklistToken(
                org.mockito.ArgumentMatchers.eq("jti-123"),
                org.mockito.ArgumentMatchers.argThat(ttl -> !ttl.isNegative() && ttl.getSeconds() <= 120 && ttl.getSeconds() >= 0)
        );
        verify(refreshTokenService).deleteAllByUser(user);
        verifyNoInteractions(passwordEncoder);
    }
}
