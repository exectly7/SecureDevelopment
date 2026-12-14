package com.example.dedus.auth.verification;

import com.example.dedus.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "email_verification_codes")
public class EmailVerificationCode {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "code_hash", nullable = false)
    private String codeHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;

    protected EmailVerificationCode() {}

    public EmailVerificationCode(User user, String codeHash, Instant expiresAt) {
        this.user = user;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
        this.failedAttempts = 0;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isLocked(Instant now) {
        return failedAttempts >= 5 && now.isBefore(expiresAt);
    }

    public void recordFailedAttempt() {
        failedAttempts++;
    }

    public void replaceCode(String codeHash, Instant expiresAt, Instant now) {
        if (!now.isBefore(this.expiresAt)) failedAttempts = 0;
        this.codeHash = codeHash;
        this.expiresAt = expiresAt;
    }
}