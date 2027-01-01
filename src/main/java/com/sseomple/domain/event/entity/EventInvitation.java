package com.sseomple.domain.event.entity;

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

    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    private LocalDateTime registeredAt;

    public boolean isRegistered() {
        return registeredAt != null;
    }

    public void register(Long userId, LocalDateTime time) {
        registeredUserId = userId;
        registeredAt = time;
    }
}
