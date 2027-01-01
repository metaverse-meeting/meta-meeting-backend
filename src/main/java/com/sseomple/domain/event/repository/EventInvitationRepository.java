package com.sseomple.domain.event.repository;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sseomple.domain.event.entity.EventInvitation;

public interface EventInvitationRepository extends JpaRepository<EventInvitation, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from EventInvitation i where i.codeHash = :codeHash")
    Optional<EventInvitation> findForRegistration(@Param("codeHash") String codeHash);

    boolean existsByEventIdAndRegisteredUserId(Long eventId, Long registeredUserId);
}
