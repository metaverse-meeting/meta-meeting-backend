package com.sseomple.domain.event.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sseomple.domain.event.entity.Event;

public interface EventRepository extends JpaRepository<Event, Long> {

    Optional<Event> findFirstByStartsAtLessThanEqualAndEndsAtGreaterThanOrderByStartsAtDescIdDesc(
            LocalDateTime startedBy, LocalDateTime endsAfter);

    Optional<Event> findFirstByStartsAtGreaterThanOrderByStartsAtAscIdAsc(LocalDateTime after);
}
