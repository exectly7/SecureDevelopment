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
    boolean existsByEmail(String email);

    User findByEmail(String email);

    User findUserById(Long id);

    List<User> findByEmailVerifiedTrueAndRolesContaining(UserRole role, Pageable pageable);

    List<User> findByEmailAndEmailVerifiedTrueAndRolesContaining(String email, UserRole role, Pageable pageable);

    Optional<User> findByIdAndEmailVerifiedTrueAndRolesContaining(long id, UserRole role);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findForUpdateById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> findByEmailForUpdate(@Param("email") String email);
}
