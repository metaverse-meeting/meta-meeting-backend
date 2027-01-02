package com.sseomple.domain.connection.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "instagram_connection_decisions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ConnectionDecision {

    public static final int VIEW_HOURS = 24;

    @Id
    private Long pairId;

    @Column(nullable = false, updatable = false)
    private long eventId;

    @Column(nullable = false, updatable = false)
    private long firstUserId;

    @Column(nullable = false, updatable = false)
    private long secondUserId;

    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    @Column(nullable = false, updatable = false)
    private LocalDateTime decisionEndsAt;

    @Column(nullable = false)
    private boolean closed;

    private Boolean firstAccepted;
    private Boolean secondAccepted;
    @Column(length = 30)
    private String firstInstagramId;
    @Column(length = 30)
    private String secondInstagramId;

    public boolean includes(long userId) {
        return firstUserId == userId || secondUserId == userId;
    }

    public boolean hasSubmitted(long userId) {
        return userId == firstUserId ? firstAccepted != null : secondAccepted != null;
    }

    public void submit(long userId, boolean accepted, String instagramId) {
        if (userId == firstUserId) {
            firstAccepted = accepted;
            firstInstagramId = instagramId;
        } else {
            secondAccepted = accepted;
            secondInstagramId = instagramId;
        }
    }

    public boolean hasBothSubmissions() {
        return firstAccepted != null && secondAccepted != null;
    }

    public boolean bothAccepted() {
        return Boolean.TRUE.equals(firstAccepted) && Boolean.TRUE.equals(secondAccepted);
    }

    public void close(boolean connected) {
        closed = true;
        if (!connected) {
            firstInstagramId = null;
            secondInstagramId = null;
        }
    }
}
