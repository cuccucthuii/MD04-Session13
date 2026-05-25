package com.rikkei.identity.service;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String BLACKLIST_PREFIX = "blacklist:";
    private static final String REVOKED_VALUE = "revoked";

    private final StringRedisTemplate stringRedisTemplate;

    public void blacklistToken(String jti, Duration ttl) {
        if (ttl.isZero() || ttl.isNegative()) {
            return;
        }

        stringRedisTemplate.opsForValue().set(BLACKLIST_PREFIX + jti, REVOKED_VALUE, ttl);
    }

    public boolean isBlacklisted(String jti) {
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(BLACKLIST_PREFIX + jti));
    }
}
