package com.sseomple.domain.campus.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/** 로그만 남기는 가짜 구현. 실제 구현을 추가할 때 삭제한다. */
@Slf4j
@Component
@Profile({"local", "test"})
public class FakeCampusRoomReleaser implements CampusRoomReleaser {

    private final Set<Long> releasedSessions = ConcurrentHashMap.newKeySet();

    @Override
    public void releaseRoom(Long campusId, Long sessionId) {
        if (releasedSessions.add(sessionId)) {
            log.info("[가짜] 방 비우기: campusId={}, sessionId={}", campusId, sessionId);
        }
    }
}
