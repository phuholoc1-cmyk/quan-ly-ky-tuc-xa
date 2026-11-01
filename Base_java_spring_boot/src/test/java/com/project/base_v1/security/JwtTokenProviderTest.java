package com.project.base_v1.security;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private static final String SECRET = "phase-8-test-secret-that-is-longer-than-32-bytes";

    @Test
    void accessAndRefreshTokensAreSignedAndExpire() {
        JwtTokenProvider provider = new JwtTokenProvider(SECRET, 900, Duration.ofDays(7));
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        String accessToken = provider.generateAccessToken(userId, "student", "USER", Set.of("PROFILE_READ"));
        String refreshToken = provider.generateRefreshToken(sessionId);

        assertEquals(userId, provider.getUserId(accessToken));
        assertEquals(sessionId, provider.getSessionId(refreshToken));
        assertTrue(provider.remainingValidity(accessToken).toSeconds() > 800);
        assertEquals(Duration.ofDays(7), provider.getRefreshTokenExpiration());
        assertNotNull(provider.validateToken(refreshToken).getBody().getExpiration());
    }

    @Test
    void rejectsWeakSigningSecret() {
        assertThrows(IllegalStateException.class,
                () -> new JwtTokenProvider("too-short", 900, Duration.ofDays(7)));
    }
}
