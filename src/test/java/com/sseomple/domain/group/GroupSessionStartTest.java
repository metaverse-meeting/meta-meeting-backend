package com.sseomple.domain.group;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.group.service.GroupSessionStarter;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;
import com.sseomple.global.websocket.ConversationMembership;
import com.sseomple.global.websocket.ConversationMembership.Kind;

@IntegrationTest
class GroupSessionStartTest {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    @Autowired
    GroupSessionStarter starter;
    @Autowired
    ConversationMembership membership;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    TransactionTemplate transactions;

    private long a;
    private long b;
    private long c;
    private long d;
    private long e;
    private long f;
    private long g;
    private long h;

    private long eventId;

    @BeforeEach
    void createUsers() {
        jdbc.update("""
                INSERT INTO events (name, starts_at, ends_at)
                VALUES ('GroupSessionStartTest', NOW(6), TIMESTAMPADD(HOUR, 1, NOW(6)))
                """);
        eventId = jdbc.queryForObject("SELECT id FROM events WHERE name = 'GroupSessionStartTest'", Long.class);
        a = user("room1");
        b = user("room2");
        c = user("room3");
        d = user("room4");
        e = user("room5");
        f = user("room6");
        g = user("room7");
        h = user("room8");
    }

    @AfterEach
    void clear() {
        jdbc.update("DELETE FROM group_sessions");
        jdbc.update("DELETE FROM events WHERE id = ?", eventId);
        jdbc.update("DELETE FROM users WHERE nickname LIKE 'room_'");
    }

    @Test
    void 네_명이_모이면_자기소개_단계로_방을_만든다() {
        LocalDateTime before = LocalDateTime.now(SEOUL);
        Long id = starter.startSession(eventId, 7L, List.of(a, b, c, d));

        assertThat(jdbc.queryForMap("SELECT event_id, campus_id, stage, round FROM group_sessions WHERE id = ?", id))
                .containsEntry("event_id", eventId)
                .containsEntry("campus_id", 7L).containsEntry("stage", "INTRO").containsEntry("round", 0);
        assertThat(jdbc.queryForObject("SELECT stage_ends_at FROM group_sessions WHERE id = ?",
                LocalDateTime.class, id))
                .isBetween(before.plusSeconds(119), LocalDateTime.now(SEOUL).plusSeconds(121));
        assertThat(jdbc.queryForList("SELECT user_id FROM group_session_members WHERE group_session_id = ?",
                Long.class, id)).containsExactlyInAnyOrder(a, b, c, d);
    }

    @Test
    void 그룹_구독은_진행_중인_방의_참가자만_허용한다() {
        Long id = starter.startSession(eventId, 7L, List.of(a, b, c, d));
        assertThat(membership.includes(Kind.GROUP, id, a)).isTrue();
        assertThat(membership.includes(Kind.GROUP, id, e)).isFalse();
        assertThat(membership.includes(Kind.PAIR, id, a)).isFalse();
        jdbc.update("UPDATE group_sessions SET stage = 'ENDED', stage_ends_at = NULL WHERE id = ?", id);
        assertThat(membership.includes(Kind.GROUP, id, a)).isFalse();
    }

    @Test
    void 대화_중인_사람이_있으면_방을_만들지_않고_나머지는_다시_시작할_수_있다() {
        starter.startSession(eventId, 7L, List.of(a, b, c, d));

        assertThatThrownBy(() -> starter.startSession(eventId, 6L, List.of(a, e, f, g)))
                .isInstanceOfSatisfying(BusinessException.class,
                        error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.ALREADY_IN_SESSION));
        assertThat(rooms()).isEqualTo(1);
        starter.startSession(eventId, 6L, List.of(e, f, g, h));
        assertThat(rooms()).isEqualTo(2);
    }

    @Test
    void 끝난_방에_있던_사람은_새_방을_시작할_수_있다() {
        Long id = starter.startSession(eventId, 7L, List.of(a, b, c, d));
        jdbc.update("UPDATE group_sessions SET stage = 'ENDED', stage_ends_at = NULL WHERE id = ?", id);

        assertThat(starter.startSession(eventId, 7L, List.of(a, b, c, d))).isNotEqualTo(id);
    }

    @Test
    void 서로_다른_네_명이_아니면_거절한다() {
        assertThatIllegalArgumentException().isThrownBy(() -> starter.startSession(eventId, 7L, List.of(a, b, c)));
        assertThatIllegalArgumentException().isThrownBy(() -> starter.startSession(eventId, 7L, List.of(a, a, b, c)));
        assertThat(rooms()).isZero();
    }

    @Test
    void 없는_회원이_섞이면_방이_남지_않는다() {
        assertThatThrownBy(() -> starter.startSession(eventId, 7L, List.of(a, b, c, Long.MAX_VALUE)))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(rooms()).isZero();
    }

    @Test
    void 같은_트랜잭션에서_뒤의_작업이_실패하면_방도_취소된다() {
        assertThatIllegalStateException().isThrownBy(() -> transactions.executeWithoutResult(status -> {
            starter.startSession(eventId, 7L, List.of(a, b, c, d));
            throw new IllegalStateException("신청권 차감 실패");
        }));
        assertThat(rooms()).isZero();
    }

    private int rooms() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM group_sessions", Integer.class);
    }

    private long user(String nickname) {
        jdbc.update("""
                INSERT INTO users (email, password_hash, nickname, school_domain, university, gender, birth_date,
                        major, avatar_code, created_at, updated_at)
                VALUES (?, 'unused', ?, 'campus.ac.kr', '테스트대학교', 'MALE', '2000-01-01',
                        '컴퓨터', 'bear', NOW(6), NOW(6))
                """, nickname + "@campus.ac.kr", nickname);
        return jdbc.queryForObject("SELECT id FROM users WHERE nickname = ?", Long.class, nickname);
    }
}
