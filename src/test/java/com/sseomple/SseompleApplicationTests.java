package com.sseomple;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;

import com.sseomple.domain.campus.service.CampusRoomReleaser;
import com.sseomple.domain.connection.service.ConnectionStarter;
import com.sseomple.domain.group.service.GroupSessionStarter;
import com.sseomple.domain.ticket.service.TicketService;

@IntegrationTest
class SseompleApplicationTests {

    @Autowired
    ApplicationContext context;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    StringRedisTemplate redisTemplate;

    @Test
    void MySQL과_Redis에_연결된다() {
        assertThat(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).isEqualTo(1);
        redisTemplate.opsForValue().set("ping", "pong");
        assertThat(redisTemplate.opsForValue().get("ping")).isEqualTo("pong");
    }

    @Test
    void 도메인_연결_인터페이스마다_구현이_하나씩_있다() {
        assertThat(context.getBeansOfType(GroupSessionStarter.class)).hasSize(1);
        assertThat(context.getBeansOfType(TicketService.class)).hasSize(1);
        assertThat(context.getBeansOfType(CampusRoomReleaser.class)).hasSize(1);
        assertThat(context.getBeansOfType(ConnectionStarter.class)).hasSize(1);
    }
}
