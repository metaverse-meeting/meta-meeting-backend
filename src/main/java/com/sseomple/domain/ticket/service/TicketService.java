package com.sseomple.domain.ticket.service;

/** 신청권을 차감하고 반환한다. */
public interface TicketService {

    /** 1회 차감한다. 남은 신청권이 없으면 NO_TICKET 예외를 던진다. */
    void useTicket(Long userId);

    /** 1회 반환한다. */
    void refundTicket(Long userId);
}
