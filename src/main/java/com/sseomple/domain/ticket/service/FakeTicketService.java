package com.sseomple.domain.ticket.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/** 로그만 남기는 가짜 구현. 실제 구현을 추가할 때 삭제한다. */
@Slf4j
@Component
@Profile({"local", "test"})
public class FakeTicketService implements TicketService {

    @Override
    public void useTicket(Long userId) {
        log.info("[가짜] 신청권 차감: userId={}", userId);
    }

    @Override
    public void refundTicket(Long userId) {
        log.info("[가짜] 신청권 반환: userId={}", userId);
    }
}
