package com.sseomple.domain.connection.service;

import java.time.OffsetDateTime;

/** 1:1 대화가 끝나면 연결 의사 확인을 시작한다. */
public interface ConnectionStarter {

    /** 같은 대화로 다시 호출하면 처음 등록한 제출 마감 시각을 반환한다. */
    OffsetDateTime startDecision(long pairId, long eventId, long userId, long otherUserId);
}
