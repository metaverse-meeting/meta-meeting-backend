package com.sseomple.domain.event.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@DynamicUpdate
@Table(name = "event_invitation_codes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class EventInvitation {

    @Id
    @Column(length = 64)
    private String codeHash;

    @Column(nullable = false, updatable = false)
    private Long eventId;

    private Long registeredUserId;

    @Column(length = 12)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 16)
    private Microphone microphone;

    public enum Microphone {
        READY, SKIPPED
    }

    public void recordMicrophone(Microphone result) {
        this.microphone = result;
    }

    public void rename(String nickname) {
        this.nickname = nickname;
    }

    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    private LocalDateTime registeredAt;

    public boolean isRegistered() {
        return registeredAt != null;
    }

    public void register(Long userId, String nickname, LocalDateTime time) {
        this.nickname = nickname;
        registeredUserId = userId;
        registeredAt = time;
    }
}
