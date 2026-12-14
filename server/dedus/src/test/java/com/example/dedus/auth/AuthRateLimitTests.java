package com.example.dedus.auth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthRateLimitTests {
    @Test
    void countsEachActionAndAddressSeparately() {
        var limit = new AuthRateLimit();
        for (int i = 0; i < 20; i++) assertTrue(limit.allow("login", "127.0.0.1"));
        assertFalse(limit.allow("login", "127.0.0.1"));
        assertTrue(limit.allow("login", "127.0.0.2"));
        assertTrue(limit.allow("forgot-password", "127.0.0.1"));
    }
}
