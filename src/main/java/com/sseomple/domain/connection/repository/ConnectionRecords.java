package com.sseomple.domain.connection.repository;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.sseomple.domain.connection.dto.ConnectionView;
import com.sseomple.domain.connection.entity.ConnectionDecision;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class ConnectionRecords {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final JdbcTemplate jdbc;

    public void open(long pairId, long eventId, long firstUserId, long secondUserId, LocalDateTime deadline) {
        jdbc.update("""
                INSERT INTO instagram_connection_decisions
                    (pair_id, event_id, first_user_id, second_user_id, decision_ends_at)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE pair_id = pair_id
                """, pairId, eventId, firstUserId, secondUserId, deadline);
    }

    public List<ConnectionView> findVisible(long userId, LocalDateTime now) {
        return jdbc.query("""
                SELECT u.nickname, u.avatar_code, e.ends_at,
                       CASE WHEN d.first_user_id = ? THEN d.second_instagram_id
                            ELSE d.first_instagram_id END AS instagram_id
                FROM instagram_connection_decisions d
                JOIN events e ON e.id = d.event_id
                JOIN users u ON u.id = CASE WHEN d.first_user_id = ? THEN d.second_user_id ELSE d.first_user_id END
                WHERE (d.first_user_id = ? OR d.second_user_id = ?)
                  AND d.closed = TRUE
                  AND d.first_instagram_id IS NOT NULL AND d.second_instagram_id IS NOT NULL
                  AND e.ends_at > ?
                ORDER BY e.ends_at DESC, d.pair_id DESC
                """, (result, index) -> new ConnectionView(result.getString("nickname"),
                        result.getString("avatar_code"), result.getString("instagram_id"),
                        result.getObject("ends_at", LocalDateTime.class).plusHours(ConnectionDecision.VIEW_HOURS)
                                .atZone(KOREA).toOffsetDateTime()),
                userId, userId, userId, userId, now.minusHours(ConnectionDecision.VIEW_HOURS));
    }

    public void clearExpiredInstagramIds(LocalDateTime now) {
        jdbc.update("""
                UPDATE instagram_connection_decisions d JOIN events e ON e.id = d.event_id
                SET d.first_instagram_id = NULL, d.second_instagram_id = NULL
                WHERE d.closed = TRUE AND d.first_instagram_id IS NOT NULL AND e.ends_at <= ?
                """, now.minusHours(ConnectionDecision.VIEW_HOURS));
    }
}
