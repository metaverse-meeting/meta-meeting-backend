package com.sseomple.domain.event.entity;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    @Column(nullable = false)
    private LocalDateTime startsAt;

    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    @Column(nullable = false)
    private LocalDateTime endsAt;

    @JdbcTypeCode(SqlTypes.LOCAL_DATE_TIME)
    private LocalDateTime entryClosesAt;

    public LocalDateTime entryDeadline() {
        return entryClosesAt == null ? endsAt : entryClosesAt;
    }

    @ElementCollection
    @CollectionTable(name = "event_open_campuses", joinColumns = @JoinColumn(name = "event_id"))
    @Column(name = "campus_key", nullable = false, length = 20)
    private Set<String> openCampusKeys = new HashSet<>();

    public boolean isOpenAt(LocalDateTime time) {
        return !time.isBefore(startsAt) && time.isBefore(endsAt);
    }

    public boolean isSpaceOpen(String spaceKey) {
        return "plaza".equals(spaceKey) || openCampusKeys.contains(spaceKey);
    }
}
