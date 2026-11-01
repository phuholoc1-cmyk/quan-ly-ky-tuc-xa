package com.project.base_v1.security;

import com.project.base_v1.exception.BusinessException;
import com.project.base_v1.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class LoginRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(LoginRateLimiter.class);

    RedisTemplate<String, String> redisTemplate;

    private final ConcurrentHashMap<String, LocalWindow> localWindows = new ConcurrentHashMap<>();

    static final int MAX_ATTEMPTS = 5;
    static final Duration WINDOW = Duration.ofMinutes(1);

    public void check(String key) {
        try {
            Long attempts = redisTemplate.opsForValue().increment(key);
            if (attempts != null && attempts == 1) redisTemplate.expire(key, WINDOW);
            if (attempts != null && attempts > MAX_ATTEMPTS) throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
        } catch (BusinessException exception) {
            throw exception;
        } catch (RuntimeException redisFailure) {
            log.warn("Redis rate limiter unavailable; using process-local fallback");
            LocalWindow window = localWindows.compute(key, (ignored, current) -> {
                Instant now = Instant.now();
                if (current == null || current.expiresAt().isBefore(now)) {
                    return new LocalWindow(new AtomicInteger(1), now.plus(WINDOW));
                }
                current.attempts().incrementAndGet();
                return current;
            });
            if (window.attempts().get() > MAX_ATTEMPTS) throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS);
        }
    }

    public void reset(String key) {
        localWindows.remove(key);
        try {
            redisTemplate.delete(key);
        } catch (RuntimeException redisFailure) {
            log.warn("Redis rate limiter reset unavailable; local state was cleared");
        }
    }

    private record LocalWindow(AtomicInteger attempts, Instant expiresAt) {}
}
