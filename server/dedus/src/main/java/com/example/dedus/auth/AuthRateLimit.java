package com.example.dedus.auth;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
class AuthRateLimit {
    private final Map<String, Integer> attempts = new HashMap<>();
    private Instant resetAt = Instant.now().plusSeconds(600);

    synchronized boolean allow(String action, String address) {
        String key = action + ":" + address;
        Instant now = Instant.now();
        if (!now.isBefore(resetAt)) {
            attempts.clear();
            resetAt = now.plusSeconds(600);
        }
        if (attempts.size() >= 10000 && !attempts.containsKey(key)) return false;
        return attempts.merge(key, 1, Integer::sum) <= 20;
    }
}
