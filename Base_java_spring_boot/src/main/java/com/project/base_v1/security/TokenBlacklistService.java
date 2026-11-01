package com.project.base_v1.security;

import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.AccessLevel;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TokenBlacklistService {

    private static final Logger log = LoggerFactory.getLogger(TokenBlacklistService.class);

    RedisTemplate<String, String> redisTemplate;

    private final ConcurrentHashMap<String, Instant> localRevocations = new ConcurrentHashMap<>();

    public void revoke(String token, Duration ttl) {
        if (token == null || token.isBlank() || ttl == null || ttl.isNegative() || ttl.isZero()) return;
        String key = key(token);
        localRevocations.put(key, Instant.now().plus(ttl));
        try {
            redisTemplate.opsForValue().set(key, "revoked", ttl);
        } catch (RuntimeException redisFailure) {
            log.warn("Redis token blacklist unavailable; using process-local fallback");
        }
    }

    public boolean isRevoked(String token) {
        String key = key(token);
        Instant localExpiry = localRevocations.get(key);
        if (localExpiry != null) {
            if (localExpiry.isAfter(Instant.now())) return true;
            localRevocations.remove(key, localExpiry);
        }
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey(key));
        } catch (RuntimeException redisFailure) {
            log.warn("Redis token blacklist unavailable; relying on process-local fallback");
            return false;
        }
    }

    private String key(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return "token:blacklist:" + HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }
}
