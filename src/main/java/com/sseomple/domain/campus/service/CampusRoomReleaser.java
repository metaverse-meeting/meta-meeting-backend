package com.sseomple.domain.campus.service;

/** 그룹 대화가 끝나면 캠퍼스의 방을 비운다. */
public interface CampusRoomReleaser {

    void releaseRoom(Long campusId);
}
