package com.project.base_v1.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.project.base_v1.config.WebSocketConfig;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class SecurityConfigurationTest {

    @Test
    void corsAllowsConfiguredOriginsWithoutWildcard() {
        SecurityConfig config = new SecurityConfig(mock(JwtAuthenticationFilter.class), new ObjectMapper(),
                "http://localhost:5173, https://ktx.example.edu.vn");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/audit-logs");

        var cors = config.corsConfigurationSource().getCorsConfiguration(request);

        assertNotNull(cors);
        assertEquals("https://ktx.example.edu.vn", cors.checkOrigin("https://ktx.example.edu.vn"));
        assertNull(cors.checkOrigin("https://attacker.example"));
        assertEquals(Boolean.TRUE, cors.getAllowCredentials());
        assertFalse(cors.getAllowedOrigins().contains("*"));
    }

    @Test
    void rejectsWildcardOnlyCorsAndWebSocketConfiguration() {
        assertThrows(IllegalStateException.class,
                () -> new SecurityConfig(mock(JwtAuthenticationFilter.class), new ObjectMapper(), "*"));
        assertThrows(IllegalStateException.class, () -> new WebSocketConfig("*"));
    }
}
