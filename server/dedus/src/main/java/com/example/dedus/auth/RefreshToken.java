package com.example.dedus.auth;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens", indexes = {
        @Index(columnList = "user_id"),
        @Index(columnList = "family_id"),
        @Index(columnList = "expires_at")
})
class RefreshToken {
    @Id
    @GeneratedValue
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "family_id", nullable = false)
    private UUID familyId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    private boolean used;

    protected RefreshToken() {}

    RefreshToken(String tokenHash, long userId, UUID familyId, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.userId = userId;
        this.familyId = familyId;
        this.expiresAt = expiresAt;
    }

    UUID getFamilyId() {
        return familyId;
    }

    Instant getExpiresAt() {
        return expiresAt;
    }

    boolean isUsed() {
        return used;
    }

    void markUsed() {
        used = true;
    }
}
