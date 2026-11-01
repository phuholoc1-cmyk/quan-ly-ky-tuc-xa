package com.project.base_v1.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.experimental.FieldDefaults;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import java.util.Set;

@Component
@FieldDefaults(level = lombok.AccessLevel.PRIVATE, makeFinal = true)
public class JwtTokenProvider {

    Key key;
    long accessTokenExpiration;
    Duration refreshTokenExpiration;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-expiration}") long expiration,
            @Value("${jwt.refresh-token-expiration}") Duration refreshTokenExpiration
    ) {
        if (secret == null || secret.getBytes(java.nio.charset.StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT secret phải có ít nhất 32 byte");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes());
        this.accessTokenExpiration = expiration * 1000;
        this.refreshTokenExpiration = refreshTokenExpiration;
    }

    public String generateAccessToken(UUID userId, String username, String role, Set<String> permissions) {
        return generateAccessToken(userId, username, role, permissions, null);
    }

    public String generateAccessToken(UUID userId, String username, String role, Set<String> permissions, String fullName) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiration);

        JwtBuilder builder = Jwts.builder()
                .setSubject(userId.toString())
                .claim("username", username)
                .claim("role", role)
                .claim("permissions", permissions);

        if (fullName != null && !fullName.isBlank()) {
            builder.claim("fullName", fullName);
        }

        return builder
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public Jws<Claims> validateToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token);
    }

    public UUID getUserId(String token) {
        return UUID.fromString(validateToken(token).getBody().getSubject());
    }

    public String generateRefreshToken(UUID sessionId) {
        Date now = new Date();
        return Jwts.builder()
                .setSubject(sessionId.toString())
                .setIssuedAt(now)
                .setExpiration(Date.from(now.toInstant().plus(refreshTokenExpiration)))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public UUID getSessionId(String refreshToken) {
        return UUID.fromString(validateToken(refreshToken).getBody().getSubject());
    }

    public Duration getRefreshTokenExpiration() {
        return refreshTokenExpiration;
    }

    public Duration remainingValidity(String token) {
        Instant expiry = validateToken(token).getBody().getExpiration().toInstant();
        Duration remaining = Duration.between(Instant.now(), expiry);
        return remaining.isNegative() || remaining.isZero() ? Duration.ofSeconds(1) : remaining;
    }

}
