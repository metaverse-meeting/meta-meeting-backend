package com.sseomple.domain.ticket.service;

/**
 * 한국 시간 기준 일일 신청권을 조회하고 차감하고 반환한다.
 *
 * <p>차감과 반환은 각각 같은 userId와 sessionId로 여러 번 호출해도 한 번만 처리해야 한다.
 */
public interface TicketService {

    /** 한국 시간으로 오늘 남은 신청권. 캠퍼스 대기방은 입장 전에 이 값을 확인한다. */
    int remainingTickets(Long userId);

    /** 그룹 대화 시작에 쓴 신청권을 1회 차감한다. 남은 신청권이 없으면 NO_TICKET 예외를 던진다. */
    void useTicket(Long userId, Long sessionId);

    /** 해당 그룹 대화에서 차감한 신청권을 원래 차감 날짜에 1회 반환한다. */
    void refundTicket(Long userId, Long sessionId);
}
