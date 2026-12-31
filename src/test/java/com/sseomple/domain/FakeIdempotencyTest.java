package com.sseomple.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.sseomple.domain.campus.service.CampusRoomReleaser;
import com.sseomple.domain.campus.service.FakeCampusRoomReleaser;
import com.sseomple.domain.ticket.service.FakeTicketService;
import com.sseomple.domain.ticket.service.TicketService;

@ExtendWith(OutputCaptureExtension.class)
class FakeIdempotencyTest {

    @Test
    void 신청권은_같은_세션에서_한_번만_차감하고_반환한다(CapturedOutput output) {
        TicketService ticketService = new FakeTicketService();

        ticketService.useTicket(12L, 501L);
        ticketService.useTicket(12L, 501L);
        ticketService.useTicket(34L, 501L);
        ticketService.useTicket(12L, 502L);
        ticketService.refundTicket(12L, 501L);
        ticketService.refundTicket(12L, 501L);

        assertThat(output.getAll().split("신청권 차감", -1)).hasSize(4);
        assertThat(output.getAll().split("신청권 반환", -1)).hasSize(2);
    }

    @Test
    void 방은_같은_세션에서_한_번만_비운다(CapturedOutput output) {
        CampusRoomReleaser campusRoomReleaser = new FakeCampusRoomReleaser();

        campusRoomReleaser.releaseRoom(7L, 501L);
        campusRoomReleaser.releaseRoom(7L, 501L);
        campusRoomReleaser.releaseRoom(7L, 502L);

        assertThat(output.getAll().split("방 비우기", -1)).hasSize(3);
    }
}
