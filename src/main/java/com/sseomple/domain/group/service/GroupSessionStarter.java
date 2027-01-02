package com.sseomple.domain.group.service;

import java.util.List;

/** 캠퍼스 대기방에 4명이 모이면 그룹 대화를 시작한다. */
public interface GroupSessionStarter {

    /** @return 시작한 그룹 대화의 sessionId */
    Long startSession(Long eventId, Long campusId, List<Long> userIds);
}
