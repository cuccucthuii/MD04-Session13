package com.rikkei.identity.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rikkei.identity.config.JwtProperties;
import com.rikkei.identity.entity.RefreshToken;
import com.rikkei.identity.entity.User;
import com.rikkei.identity.repository.RefreshTokenRepository;
import com.rikkei.identity.repository.UserRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Test
    void shouldCreateRefreshTokenForUser() {
        RefreshTokenService refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                userRepository,
                new JwtProperties("secretsecretsecretsecretsecretsecret", 900000, 604800000)
        );
        UUID userId = UUID.randomUUID();
        User user = User.builder()
                .id(userId)
                .username("alice")
                .password("secret")
                .role("ADMIN")
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Instant beforeCreation = Instant.now();
        RefreshToken result = refreshTokenService.createRefreshToken(userId);
        Instant afterCreation = Instant.now();

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        RefreshToken savedToken = captor.getValue();

        assertThat(result).isSameAs(savedToken);
        assertThat(savedToken.getToken()).isNotBlank();
        assertThat(savedToken.getUser()).isEqualTo(user);
        assertThat(savedToken.getExpiryDate())
                .isAfter(beforeCreation.plusMillis(604800000L).minusSeconds(1))
                .isBefore(afterCreation.plusMillis(604800000L).plusSeconds(1));
    }

    @Test
    void shouldDeleteExpiredRefreshToken() {
        RefreshTokenService refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                userRepository,
                new JwtProperties("secretsecretsecretsecretsecretsecret", 900000, 604800000)
        );
        RefreshToken expiredToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .token(UUID.randomUUID().toString())
                .expiryDate(Instant.now().minusSeconds(60))
                .user(User.builder().id(UUID.randomUUID()).username("alice").password("secret").role("ADMIN").build())
                .build();

        ResponseStatusException exception = org.assertj.core.api.Assertions.catchThrowableOfType(
                () -> refreshTokenService.verifyExpiration(expiredToken),
                ResponseStatusException.class
        );

        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(exception.getReason()).isEqualTo("Refresh token expired");
        verify(refreshTokenRepository).delete(expiredToken);
    }

    @Test
    void shouldKeepValidRefreshToken() {
        RefreshTokenService refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                userRepository,
                new JwtProperties("secretsecretsecretsecretsecretsecret", 900000, 604800000)
        );
        RefreshToken validToken = RefreshToken.builder()
                .id(UUID.randomUUID())
                .token(UUID.randomUUID().toString())
                .expiryDate(Instant.now().plusSeconds(60))
                .user(User.builder().id(UUID.randomUUID()).username("alice").password("secret").role("ADMIN").build())
                .build();

        RefreshToken result = refreshTokenService.verifyExpiration(validToken);

        assertThat(result).isSameAs(validToken);
        verify(refreshTokenRepository, never()).delete(any(RefreshToken.class));
    }

    @Test
    void shouldThrowForbiddenWhenRefreshTokenDoesNotExist() {
        RefreshTokenService refreshTokenService = new RefreshTokenService(
                refreshTokenRepository,
                userRepository,
                new JwtProperties("secretsecretsecretsecretsecretsecret", 900000, 604800000)
        );
        when(refreshTokenRepository.findByToken("missing-token")).thenReturn(Optional.empty());

        ResponseStatusException exception = org.assertj.core.api.Assertions.catchThrowableOfType(
                () -> refreshTokenService.findByToken("missing-token"),
                ResponseStatusException.class
        );

        assertThat(exception.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(exception.getReason()).isEqualTo("Refresh token is invalid");
    }
}
