package com.smartrecipe.smartrecipe_backend.service;

import com.smartrecipe.smartrecipe_backend.exception.AiServiceException;
import com.smartrecipe.smartrecipe_backend.exception.DuplicateResourceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiGenerationLock {
    private static final Duration LOCK_TTL = Duration.ofSeconds(90);
    private static final DefaultRedisScript<Long> RELEASE_SCRIPT = new DefaultRedisScript<>(
            "if redis.call('get', KEYS[1]) == ARGV[1] then "
                    + "return redis.call('del', KEYS[1]) else return 0 end", Long.class);

    private final StringRedisTemplate redisTemplate;

    public <T> T withLock(Long userId, Supplier<T> work) {
        String key = "ai:generation:lock:user:" + userId;
        String token = UUID.randomUUID().toString();
        Boolean acquired;
        try {
            acquired = redisTemplate.opsForValue().setIfAbsent(key, token, LOCK_TTL);
        } catch (DataAccessException e) {
            throw new AiServiceException("Không thể kiểm tra yêu cầu AI đang xử lý. Vui lòng thử lại sau.", e);
        }
        if (acquired == null) {
            throw new AiServiceException("Không thể kiểm tra yêu cầu AI đang xử lý. Vui lòng thử lại sau.");
        }
        if (!acquired) {
            throw new DuplicateResourceException("Một gợi ý AI của bạn đang xử lý. Vui lòng chờ hoàn tất.");
        }

        try {
            return work.get();
        } finally {
            try {
                redisTemplate.execute(RELEASE_SCRIPT, List.of(key), token);
            } catch (DataAccessException e) {
                // Redis tự xóa khóa khi hết TTL; không biến kết quả AI đã lưu thành lỗi.
                log.warn("Không thể giải phóng khóa gợi ý AI cho user={}", userId, e);
            }
        }
    }
}
