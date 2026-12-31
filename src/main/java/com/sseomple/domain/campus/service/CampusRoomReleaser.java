package com.sseomple.domain.campus.service;

/** 그룹 대화가 끝나면 캠퍼스의 방을 비운다. */
public interface CampusRoomReleaser {

    /** 같은 sessionId로 여러 번 호출해도 한 번만 처리해야 한다. */
    void releaseRoom(Long campusId, Long sessionId);
}
