package com.project.base_v1.security;

import com.project.base_v1.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisTemplate;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityFallbackTest {

    @Test
    void loginRateLimiterKeepsProtectingApplicationWhenRedisIsUnavailable() {
        @SuppressWarnings("unchecked")
        RedisTemplate<String, String> redis = mock(RedisTemplate.class);
        when(redis.opsForValue()).thenThrow(new RuntimeException("Redis unavailable"));
        LoginRateLimiter limiter = new LoginRateLimiter(redis);

        for (int attempt = 0; attempt < 5; attempt++) {
            assertDoesNotThrow(() -> limiter.check("login:test-client"));
        }
        assertThrows(BusinessException.class, () -> limiter.check("login:test-client"));
    }

    @Test
    void tokenRevocationUsesHashedProcessLocalFallbackWhenRedisIsUnavailable() {
        @SuppressWarnings("unchecked")
        RedisTemplate<String, String> redis = mock(RedisTemplate.class);
        when(redis.opsForValue()).thenThrow(new RuntimeException("Redis unavailable"));
        TokenBlacklistService blacklist = new TokenBlacklistService(redis);

        blacklist.revoke("sensitive.jwt.value", Duration.ofMinutes(5));

        assertTrue(blacklist.isRevoked("sensitive.jwt.value"));
        assertFalse(blacklist.isRevoked("another.jwt.value"));
    }
}
