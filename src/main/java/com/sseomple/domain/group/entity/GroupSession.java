package com.sseomple.domain.group.entity;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.sseomple.global.config.BaseTimeEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "group_sessions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupSession extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long eventId;

    @Column(nullable = false, updatable = false)
    private Long campusId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private GroupStage stage;

    /** 대화 회차(1~3). 자기소개에서는 0이다. */
    @Column(nullable = false)
    private int round;

    /** 현재 단계가 끝나는 한국 시각. 그룹 대화가 끝나면 비운다. */
    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    private LocalDateTime stageEndsAt;

    @ElementCollection
    @CollectionTable(name = "group_session_members", joinColumns = @JoinColumn(name = "group_session_id"))
    @Column(name = "user_id", nullable = false)
    private Set<Long> memberIds = new HashSet<>();

    public GroupSession(long eventId, Long campusId, Set<Long> memberIds, LocalDateTime introEndsAt) {
        this.eventId = eventId;
        this.campusId = campusId;
        this.memberIds.addAll(memberIds);
        this.stage = GroupStage.INTRO;
        this.stageEndsAt = introEndsAt;
    }
}
