package com.sseomple.domain.campus.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/** 로그만 남기는 가짜 구현. 실제 구현을 추가할 때 삭제한다. */
@Slf4j
@Component
@Profile({"local", "test"})
public class FakeCampusRoomReleaser implements CampusRoomReleaser {

    @Override
    public void releaseRoom(Long campusId) {
        log.info("[가짜] 방 비우기: campusId={}", campusId);
    }
}
