package com.sseomple.domain.group.repository;

import java.util.Collection;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.sseomple.domain.group.entity.GroupSession;

public interface GroupSessionRepository extends JpaRepository<GroupSession, Long> {

    @Query("""
            select count(s) > 0 from GroupSession s join s.memberIds memberId
            where s.id = :sessionId and memberId = :userId
              and s.stage <> com.sseomple.domain.group.entity.GroupStage.ENDED
            """)
    boolean isActiveMember(@Param("sessionId") long sessionId, @Param("userId") long userId);

    /** 끝나지 않은 그룹 대화에 한 명이라도 참가 중인지 확인한다. */
    @Query("""
            select count(s) > 0 from GroupSession s join s.memberIds memberId
            where memberId in :userIds and s.stage <> com.sseomple.domain.group.entity.GroupStage.ENDED
            """)
    boolean existsActiveWithAnyMember(@Param("userIds") Collection<Long> userIds);
}
