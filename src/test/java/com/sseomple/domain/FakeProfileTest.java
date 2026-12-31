package com.sseomple.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.sseomple.domain.campus.service.CampusRoomReleaser;
import com.sseomple.domain.campus.service.FakeCampusRoomReleaser;
import com.sseomple.domain.connection.service.ConnectionStarter;
import com.sseomple.domain.connection.service.FakeConnectionStarter;
import com.sseomple.domain.group.service.FakeGroupSessionStarter;
import com.sseomple.domain.group.service.GroupSessionStarter;
import com.sseomple.domain.ticket.service.FakeTicketService;
import com.sseomple.domain.ticket.service.TicketService;

class FakeProfileTest {

    @ParameterizedTest
    @CsvSource({"local,1", "test,1", "dev,0"})
    void 가짜_구현은_local과_test에서만_등록된다(String profile, int expected) {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles(profile);
            context.register(FakeGroupSessionStarter.class, FakeTicketService.class,
                    FakeCampusRoomReleaser.class, FakeConnectionStarter.class);
            context.refresh();

            assertThat(context.getBeansOfType(GroupSessionStarter.class)).hasSize(expected);
            assertThat(context.getBeansOfType(TicketService.class)).hasSize(expected);
            assertThat(context.getBeansOfType(CampusRoomReleaser.class)).hasSize(expected);
            assertThat(context.getBeansOfType(ConnectionStarter.class)).hasSize(expected);
        }
    }
}
