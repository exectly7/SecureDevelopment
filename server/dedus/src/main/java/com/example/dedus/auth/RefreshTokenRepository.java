package com.example.dedus.auth;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    @Query("select t.userId from RefreshToken t where t.tokenHash = ?1")
    Optional<Long> findOwner(String hash);

    Optional<RefreshToken> findByTokenHash(String hash);

    @Modifying
    @Query("delete from RefreshToken t where t.familyId = ?1")
    void revokeFamily(UUID familyId);

    @Modifying
    @Query("delete from RefreshToken t where t.userId = ?1")
    void revokeAll(long userId);

    @Modifying
    @Query("delete from RefreshToken t where t.expiresAt <= ?1")
    void deleteExpired(Instant now);
}
