package com.smartrecipe.smartrecipe_backend.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.data.redis.RedisConnectionFailureException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CacheConfigTest {

    @Test
    @DisplayName("CacheErrorHandler bỏ qua lỗi Redis khi get/put/evict/clear để API vẫn fallback về DB")
    void cacheErrorHandlerSwallowsRedisFailuresForGracefulFallback() {
        CacheConfig config = new CacheConfig();
        CacheErrorHandler errorHandler = config.errorHandler();
        assertNotNull(errorHandler);

        Cache cache = mock(Cache.class);
        when(cache.getName()).thenReturn("aisles");
        RuntimeException redisDown = new RedisConnectionFailureException("Upstash connection refused");

        assertDoesNotThrow(() -> errorHandler.handleCacheGetError(redisDown, cache, "SimpleKey []"));
        assertDoesNotThrow(() -> errorHandler.handleCachePutError(redisDown, cache, "SimpleKey []", "payload"));
        assertDoesNotThrow(() -> errorHandler.handleCacheEvictError(redisDown, cache, "SimpleKey []"));
        assertDoesNotThrow(() -> errorHandler.handleCacheClearError(redisDown, cache));
    }
}
