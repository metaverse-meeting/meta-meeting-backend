package com.sseomple.domain.group.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.group.entity.GroupSession;
import com.sseomple.domain.group.repository.GroupSessionRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

@Service
public class GroupSessions implements GroupSessionStarter {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final int MEMBER_COUNT = 4;

    private final GroupSessionRepository sessions;
    private final Duration introDuration;

    public GroupSessions(GroupSessionRepository sessions,
            @Value("${app.group.intro-duration}") Duration introDuration) {
        this.sessions = sessions;
        this.introDuration = introDuration;
    }

    @Override
    @Transactional
    public Long startSession(Long campusId, List<Long> userIds) {
        Set<Long> memberIds = new HashSet<>(userIds);
        if (userIds.size() != MEMBER_COUNT || memberIds.size() != MEMBER_COUNT) {
            throw new IllegalArgumentException("그룹 대화는 서로 다른 4명으로 시작해야 합니다.");
        }
        // shortcut: 동시에 시작되는 두 방의 중복 참가는 거르지 못한다. campus가 중복 대기를 막지 않으면 보완한다.
        if (sessions.existsActiveWithAnyMember(memberIds)) {
            throw new BusinessException(ErrorCode.ALREADY_IN_SESSION);
        }
        LocalDateTime introEndsAt = LocalDateTime.now(SEOUL).plus(introDuration);
        return sessions.saveAndFlush(new GroupSession(campusId, memberIds, introEndsAt)).getId();
    }
}
