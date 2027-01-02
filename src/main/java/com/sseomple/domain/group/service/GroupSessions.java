package com.sseomple.domain.group.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.group.dto.GroupSessionResponses.Campus;
import com.sseomple.domain.group.dto.GroupSessionResponses.GroupSessionInfo;
import com.sseomple.domain.group.dto.GroupSessionResponses.Member;
import com.sseomple.domain.group.entity.GroupSession;
import com.sseomple.domain.group.repository.GroupSessionRepository;
import com.sseomple.domain.user.dto.UserResponses.Profile;
import com.sseomple.domain.user.service.UserAccounts;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;
import com.sseomple.global.websocket.ConversationMembership;

@Service
public class GroupSessions implements GroupSessionStarter, ConversationMembership {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final int MEMBER_COUNT = 4;

    private final GroupSessionRepository sessions;
    private final UserAccounts users;
    private final Duration introDuration;

    public GroupSessions(GroupSessionRepository sessions, UserAccounts users,
            @Value("${app.group.intro-duration}") Duration introDuration) {
        this.sessions = sessions;
        this.users = users;
        this.introDuration = introDuration;
    }

    @Override
    @Transactional
    public Long startSession(long eventId, Long campusId, List<Long> userIds) {
        Set<Long> memberIds = new HashSet<>(userIds);
        if (userIds.size() != MEMBER_COUNT || memberIds.size() != MEMBER_COUNT) {
            throw new IllegalArgumentException("그룹 대화는 서로 다른 4명으로 시작해야 합니다.");
        }
        // shortcut: 이 트랜잭션의 첫 조회 뒤에 커밋된 방은 보이지 않는다. campus가 중복 시작을 막지 않으면 보완한다.
        if (sessions.existsActiveWithAnyMember(memberIds)) {
            throw new BusinessException(ErrorCode.ALREADY_IN_SESSION);
        }
        LocalDateTime introEndsAt = LocalDateTime.now(SEOUL).plus(introDuration);
        return sessions.saveAndFlush(new GroupSession(eventId, campusId, memberIds, introEndsAt)).getId();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean includes(Kind kind, long conversationId, long userId) {
        return kind == Kind.GROUP && sessions.isActiveMember(conversationId, userId);
    }

    @Transactional(readOnly = true)
    public GroupSessionInfo getSession(Long userId, Long sessionId) {
        GroupSession session = sessions.findById(sessionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (!session.getMemberIds().contains(userId)) {
            throw new BusinessException(ErrorCode.NOT_SESSION_MEMBER);
        }
        LocalDateTime endsAt = session.getStageEndsAt();
        List<Member> members = users.profiles(session.getMemberIds()).entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> member(entry.getKey(), entry.getValue()))
                .toList();
        return new GroupSessionInfo(session.getId(), new Campus(session.getCampusId()), session.getStage(),
                session.getRound(), endsAt == null ? null : endsAt.atZone(SEOUL).toOffsetDateTime(), members);
    }

    private static Member member(Long userId, Profile profile) {
        return new Member(userId, profile.nickname(), profile.avatarCode(), profile.university(), profile.major(),
                profile.age(), profile.mbti(), profile.introduction());
    }
}
