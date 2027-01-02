package com.sseomple.domain.group.service;

import java.util.List;

/** 캠퍼스 대기방에 4명이 모이면 그룹 대화를 시작한다. */
public interface GroupSessionStarter {

    /**
     * 서로 다른 회원 4명으로 방을 만든다. 끝나지 않은 그룹 대화에 있는 사람이 있으면 ALREADY_IN_SESSION 예외를 던진다.
     *
     * <p>4명의 useTicket과 같은 트랜잭션에서 호출해야 한다. 그래야 신청권이 없는 사람이 있을 때 방도 함께 취소된다.
     *
     * <p>호출한 트랜잭션이 먼저 조회를 했다면, 그 뒤에 커밋된 방은 보이지 않아 중복 참가를 거르지 못한다. 같은 사람이 두 번
     * 시작되지 않도록 호출하는 쪽에서 막아야 한다.
     *
     * @param eventId 대기 신청 시 서버가 확인한 행사 ID
     * @return 시작한 그룹 대화의 sessionId
     */
    Long startSession(long eventId, Long campusId, List<Long> userIds);
}
