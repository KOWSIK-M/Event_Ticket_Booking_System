package com.incubyte.booking.auth.service;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {
    private static final String SECRET = "unit-test-signing-secret-that-is-at-least-32-bytes";

    @Test
    void generatedTokenContainsEmailAndRole() {
        JwtService service = new JwtService(SECRET, 60_000);
        String token = service.generate("sam@example.com", "USER");

        assertEquals("sam@example.com", service.subject(token));
        assertEquals("USER", service.role(token));
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        String token = new JwtService(SECRET, 60_000).generate("sam@example.com", "USER");
        JwtService otherKey = new JwtService("another-test-signing-secret-that-is-32-bytes", 60_000);

        assertThrows(JwtException.class, () -> otherKey.subject(token));
    }

    @Test
    void rejectsSigningSecretShorterThanHmacMinimum() {
        assertThrows(IllegalArgumentException.class, () -> new JwtService("too-short", 60_000));
    }
}
