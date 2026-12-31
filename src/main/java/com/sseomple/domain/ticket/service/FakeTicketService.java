package com.sseomple.domain.ticket.service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

/** 로그만 남기는 가짜 구현. 실제 구현을 추가할 때 삭제한다. */
@Slf4j
@Component
@Profile({"local", "test"})
public class FakeTicketService implements TicketService {

    private final Set<Usage> used = ConcurrentHashMap.newKeySet();
    private final Set<Usage> refunded = ConcurrentHashMap.newKeySet();

    @Override
    public void useTicket(Long userId, Long sessionId) {
        if (used.add(new Usage(userId, sessionId))) {
            log.info("[가짜] 신청권 차감: userId={}, sessionId={}", userId, sessionId);
        }
    }

    @Override
    public void refundTicket(Long userId, Long sessionId) {
        if (refunded.add(new Usage(userId, sessionId))) {
            log.info("[가짜] 신청권 반환: userId={}, sessionId={}", userId, sessionId);
        }
    }

    private record Usage(Long userId, Long sessionId) {
    }
}
