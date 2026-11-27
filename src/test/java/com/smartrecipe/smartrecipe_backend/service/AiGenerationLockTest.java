package com.smartrecipe.smartrecipe_backend.service;

import com.smartrecipe.smartrecipe_backend.exception.DuplicateResourceException;
import com.smartrecipe.smartrecipe_backend.exception.AiServiceException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.RedisConnectionFailureException;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiGenerationLockTest {
    @Mock StringRedisTemplate redisTemplate;
    @Mock ValueOperations<String, String> values;

    private AiGenerationLock lock;

    @BeforeEach
    void setUp() {
        lock = new AiGenerationLock(redisTemplate);
    }

    @Test
    void runsWorkAndReleasesTheLock() {
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);

        assertThat(lock.withLock(7L, () -> "recipe")).isEqualTo("recipe");
        verify(redisTemplate).execute(any(), any(), anyString());
    }

    @Test
    void rejectsSecondRequestBeforeRunningWork() {
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(false);

        assertThatThrownBy(() -> lock.withLock(7L, () -> "recipe"))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("đang xử lý");
        verify(redisTemplate, never()).execute(any(), any(), anyString());
    }

    @Test
    void releasesTheLockWhenWorkFails() {
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);

        assertThatThrownBy(() -> lock.withLock(7L, () -> { throw new IllegalStateException("AI failed"); }))
                .isInstanceOf(IllegalStateException.class);
        verify(redisTemplate).execute(any(), any(), anyString());
    }

    @Test
    void doesNotCallAiWhenRedisIsUnavailable() {
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenThrow(new RedisConnectionFailureException("Redis unavailable"));

        assertThatThrownBy(() -> lock.withLock(7L, () -> "recipe"))
                .isInstanceOf(AiServiceException.class)
                .hasMessageContaining("Không thể kiểm tra");
        verify(redisTemplate, never()).execute(any(), any(), anyString());
    }

    @Test
    void releaseFailureDoesNotDiscardSuccessfulAiResult() {
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.setIfAbsent(anyString(), anyString(), any(Duration.class))).thenReturn(true);
        when(redisTemplate.execute(any(), any(), anyString()))
                .thenThrow(new RedisConnectionFailureException("Redis unavailable"));

        assertThat(lock.withLock(7L, () -> "recipe")).isEqualTo("recipe");
    }
}
