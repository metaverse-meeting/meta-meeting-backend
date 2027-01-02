package com.sseomple.domain.connection.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sseomple.domain.connection.entity.ConnectionDecision;

public interface ConnectionDecisionRepository extends JpaRepository<ConnectionDecision, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from ConnectionDecision d where d.pairId = :pairId")
    Optional<ConnectionDecision> findForUpdate(@Param("pairId") long pairId);

    @Query("""
            select d.pairId from ConnectionDecision d
            where d.closed = false and d.decisionEndsAt <= :now
            order by d.decisionEndsAt, d.pairId
            """)
    List<Long> findDuePairIds(@Param("now") LocalDateTime now, Pageable limit);
}
