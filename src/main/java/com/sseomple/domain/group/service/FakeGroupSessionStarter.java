package com.sseomple.domain.group.service;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/** 로그만 남기는 가짜 구현. 실제 구현을 추가할 때 삭제한다. */
@Slf4j
@Component
@Profile({"local", "test"})
public class FakeGroupSessionStarter implements GroupSessionStarter {

    private final AtomicLong sequence = new AtomicLong();

    @Override
    public Long startSession(Long eventId, Long campusId, List<Long> userIds) {
        long sessionId = sequence.incrementAndGet();
        log.info("[가짜] 그룹 시작: eventId={}, campusId={}, userIds={}, sessionId={}", eventId, campusId, userIds, sessionId);
        return sessionId;
    }
}
