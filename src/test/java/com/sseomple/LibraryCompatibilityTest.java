package com.sseomple;

import static org.assertj.core.api.Assertions.assertThat;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.Jwts;
import io.livekit.server.AccessToken;
import io.livekit.server.RoomJoin;
import io.livekit.server.RoomName;
import livekit.LivekitModels;

/** Spring Boot가 바꾼 하위 의존성 버전에서도 라이브러리가 동작하는지 확인한다. */
class LibraryCompatibilityTest {

    @Test
    void JWT를_만들고_검증한다() {
        SecretKey key = Jwts.SIG.HS256.key().build();
        String token = Jwts.builder().subject("12").signWith(key).compact();

        assertThat(Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject())
                .isEqualTo("12");
    }

    @Test
    void LiveKit_토큰과_메시지를_만든다() throws Exception {
        AccessToken token = new AccessToken("test-key", "test-secret-test-secret-test-secret");
        token.setIdentity("12");
        token.addGrants(new RoomJoin(true), new RoomName("group-501"));
        assertThat(token.toJwt().split("\\.")).hasSize(3);

        LivekitModels.Room room = LivekitModels.Room.newBuilder().setName("group-501").build();
        assertThat(LivekitModels.Room.parseFrom(room.toByteArray()).getName()).isEqualTo("group-501");
    }
}
