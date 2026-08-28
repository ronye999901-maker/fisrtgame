package com.werewolf.game;

import com.werewolf.game.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        // 256-bit key for HMAC-SHA256
        ReflectionTestUtils.setField(jwtService, "jwtSecret", "404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970");
        ReflectionTestUtils.setField(jwtService, "jwtExpirationMs", 3600000L); // 1 hour
    }

    @Test
    @DisplayName("Should generate token and extract correct claims")
    void testTokenGenerationAndExtraction() {
        String token = jwtService.generateToken(1L, "sayan", "sayan@example.com");

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertEquals("sayan", jwtService.extractUsername(token));
        assertEquals(1L, jwtService.extractUserId(token));
        assertTrue(jwtService.isTokenValid(token, "sayan"));
        assertFalse(jwtService.isTokenValid(token, "otheruser"));
    }
}
