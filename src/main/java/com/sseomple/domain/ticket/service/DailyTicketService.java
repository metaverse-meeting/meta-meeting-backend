package com.sseomple.domain.ticket.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DailyTicketService implements TicketService {

    private static final int DAILY_LIMIT = 3;
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final JdbcTemplate jdbc;

    @Override
    @Transactional(readOnly = true)
    public int remainingTickets(Long userId) {
        int used = jdbc.queryForObject("""
                SELECT COALESCE((
                    SELECT used_count FROM ticket_daily_balances WHERE user_id = ? AND ticket_date = ?
                ), 0)
                """, Integer.class, userId, LocalDate.now(KOREA));
        return DAILY_LIMIT - used;
    }

    @Override
    @Transactional
    public void useTicket(Long userId, Long sessionId) {
        LocalDate today = LocalDate.now(KOREA);
        try {
            jdbc.update("INSERT INTO ticket_usages (user_id, session_id, ticket_date) VALUES (?, ?, ?)",
                    userId, sessionId, today);
        } catch (DuplicateKeyException e) {
            return;
        }

        jdbc.update("""
                INSERT INTO ticket_daily_balances (user_id, ticket_date, used_count) VALUES (?, ?, 0)
                ON DUPLICATE KEY UPDATE used_count = used_count
                """, userId, today);
        int updated = jdbc.update("""
                UPDATE ticket_daily_balances SET used_count = used_count + 1
                WHERE user_id = ? AND ticket_date = ? AND used_count < ?
                """, userId, today, DAILY_LIMIT);
        if (updated == 0) {
            throw new BusinessException(ErrorCode.NO_TICKET);
        }
    }

    @Override
    @Transactional
    public void refundTicket(Long userId, Long sessionId) {
        List<LocalDate> chargedDates = jdbc.query("""
                SELECT ticket_date FROM ticket_usages WHERE user_id = ? AND session_id = ? AND refunded = FALSE
                FOR UPDATE
                """, (result, row) -> result.getObject("ticket_date", LocalDate.class), userId, sessionId);
        if (chargedDates.isEmpty()) {
            return;
        }

        jdbc.update("UPDATE ticket_usages SET refunded = TRUE WHERE user_id = ? AND session_id = ?",
                userId, sessionId);
        int updated = jdbc.update("""
                UPDATE ticket_daily_balances SET used_count = used_count - 1
                WHERE user_id = ? AND ticket_date = ? AND used_count > 0
                """, userId, chargedDates.getFirst());
        if (updated != 1) {
            throw new IllegalStateException("차감한 신청권의 일별 사용량을 찾을 수 없습니다.");
        }
    }
}
