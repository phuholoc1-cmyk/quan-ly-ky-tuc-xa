package com.project.base_v1.config;

import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

class CacheFallbackTest {
    @Test
    void redisFailureIsIgnoredSoDatabaseFlowCanContinue() {
        Cache cache = mock(Cache.class);
        when(cache.getName()).thenReturn("dashboard_reports");
        var handler = new CacheConfig(new CacheProperties()).errorHandler();

        assertDoesNotThrow(() -> handler.handleCacheGetError(new RuntimeException("Redis unavailable"), cache, "dashboard"));
        assertDoesNotThrow(() -> handler.handleCachePutError(new RuntimeException("Redis unavailable"), cache, "dashboard", new Object()));
    }
}
