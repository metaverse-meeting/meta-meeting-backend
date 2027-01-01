package com.sseomple.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.sseomple.domain.campus.service.CampusRoomReleaser;
import com.sseomple.domain.campus.service.FakeCampusRoomReleaser;

@ExtendWith(OutputCaptureExtension.class)
class FakeIdempotencyTest {

    @Test
    void 방은_같은_세션에서_한_번만_비운다(CapturedOutput output) {
        CampusRoomReleaser campusRoomReleaser = new FakeCampusRoomReleaser();

        campusRoomReleaser.releaseRoom(7L, 501L);
        campusRoomReleaser.releaseRoom(7L, 501L);
        campusRoomReleaser.releaseRoom(7L, 502L);

        assertThat(output.getAll().split("방 비우기", -1)).hasSize(3);
    }
}
