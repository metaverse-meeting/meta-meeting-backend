package com.sseomple.domain.user.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "user_auth_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserAuthSession {

    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Column(nullable = false, unique = true, length = 64)
    private String refreshTokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    public UserAuthSession(String id, Long userId, String refreshTokenHash, Instant expiresAt) {
        this.id = id;
        this.userId = userId;
        rotate(refreshTokenHash, expiresAt);
    }

    public void rotate(String refreshTokenHash, Instant expiresAt) {
        this.refreshTokenHash = refreshTokenHash;
        this.expiresAt = expiresAt;
    }
}
