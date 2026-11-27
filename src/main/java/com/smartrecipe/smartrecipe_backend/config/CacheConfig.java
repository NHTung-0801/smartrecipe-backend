package com.smartrecipe.smartrecipe_backend.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;

import java.time.Duration;

@Slf4j
@Configuration
@EnableCaching
public class CacheConfig implements CachingConfigurer {

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.activateDefaultTyping(LaissezFaireSubTypeValidator.instance, ObjectMapper.DefaultTyping.NON_FINAL, JsonTypeInfo.As.PROPERTY);

        RedisSerializationContext.SerializationPair<Object> jsonSerializer =
                RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer(mapper));

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(30))
                .serializeValuesWith(jsonSerializer)
                .disableCachingNullValues();

        // Cấu hình riêng cho Master Data - TTL dài hơn (ít thay đổi)
        RedisCacheConfiguration masterDataConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofHours(1))
                .serializeValuesWith(jsonSerializer)
                .disableCachingNullValues();

        // Cấu hình riêng cho search - TTL ngắn hơn (kết quả thay đổi thường xuyên)
        RedisCacheConfiguration searchConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(15))
                .serializeValuesWith(jsonSerializer)
                .disableCachingNullValues();

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                // Aisles
                .withCacheConfiguration("aisles", masterDataConfig)
                .withCacheConfiguration("aisle", masterDataConfig)
                // Tags
                .withCacheConfiguration("tags", masterDataConfig)
                .withCacheConfiguration("tag", masterDataConfig)
                // Ingredients
                .withCacheConfiguration("ingredients_search", searchConfig)
                .withCacheConfiguration("ingredients_by_aisle", masterDataConfig)
                .withCacheConfiguration("ingredient", masterDataConfig)
                // Unit Conversions
                .withCacheConfiguration("unit_conversions", masterDataConfig)
                .withCacheConfiguration("unit_conversions_by_ingredient", masterDataConfig)
                .withCacheConfiguration("unit_conversions_generic", masterDataConfig)
                // Explore CMS
                .withCacheConfiguration("explore_cms", masterDataConfig)
                .build();
    }

    /**
     * Khi Redis cache gián đoạn hoặc timeout, bỏ qua lỗi cache để @Cacheable/@CacheEvict
     * tự động fallback về DB thay vì làm sập API (503).
     */
    @Override
    @Bean
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException ex, Cache cache, Object key) {
                log.warn("Redis cache GET fallback to DB (cache={}, key={}): {}",
                        cache != null ? cache.getName() : "unknown", key, ex.getMessage());
            }

            @Override
            public void handleCachePutError(RuntimeException ex, Cache cache, Object key, Object value) {
                log.warn("Redis cache PUT skipped (cache={}, key={}): {}",
                        cache != null ? cache.getName() : "unknown", key, ex.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException ex, Cache cache, Object key) {
                log.warn("Redis cache EVICT skipped (cache={}, key={}): {}",
                        cache != null ? cache.getName() : "unknown", key, ex.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException ex, Cache cache) {
                log.warn("Redis cache CLEAR skipped (cache={}): {}",
                        cache != null ? cache.getName() : "unknown", ex.getMessage());
            }
        };
    }
}