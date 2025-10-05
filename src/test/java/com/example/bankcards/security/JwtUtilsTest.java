package com.example.bankcards.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtUtilsTest {

    private final JwtUtils jwtUtils = new JwtUtils();

    @Test
    void generateAndValidateJwtToken_ShouldWork() {
        // Setup
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", "test-secret-key-12345678901234567890");
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", 3600000);

        // Given
        Authentication authentication = mock(Authentication.class);
        UserPrincipal userPrincipal = new UserPrincipal(1L, "testuser", "test@email.com",
                "password", Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")));

        when(authentication.getPrincipal()).thenReturn(userPrincipal);

        // When
        String token = jwtUtils.generateJwtToken(authentication);
        boolean isValid = jwtUtils.validateJwtToken(token);
        String username = jwtUtils.getUserNameFromJwtToken(token);

        // Then
        assertTrue(isValid);
        assertEquals("testuser", username);
    }

    @Test
    void validateJwtToken_ShouldReturnFalse_ForInvalidToken() {
        // Setup
        ReflectionTestUtils.setField(jwtUtils, "jwtSecret", "test-secret-key-12345678901234567890");

        // When & Then
        assertFalse(jwtUtils.validateJwtToken("invalid.token.here"));
    }
}