package com.example.dedus.user;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    List<User> findByEmailContainingIgnoreCase(String email, Pageable pageable);

    List<User> findByEmailVerifiedTrueAndRolesContaining(UserRole role, Pageable pageable);

    List<User> findByEmailIgnoreCaseAndEmailVerifiedTrueAndRolesContaining(String email, UserRole role, Pageable pageable);

    Optional<User> findByIdAndEmailVerifiedTrueAndRolesContaining(long id, UserRole role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findForUpdateById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where lower(trim(u.email)) = lower(:email)")
    Optional<User> findByEmailForUpdate(@Param("email") String email);
}
