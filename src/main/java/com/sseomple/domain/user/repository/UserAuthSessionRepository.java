package com.sseomple.domain.user.repository;

import java.time.Instant;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import com.sseomple.domain.user.entity.UserAuthSession;

public interface UserAuthSessionRepository extends JpaRepository<UserAuthSession, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserAuthSession> findByRefreshTokenHash(String refreshTokenHash);

    boolean existsByIdAndUserIdAndExpiresAtAfter(String id, Long userId, Instant cutoff);
}
