package com.sseomple.global.websocket;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.user.entity.User;
import com.sseomple.domain.user.repository.UserRepository;
import com.sseomple.domain.user.service.UserAccounts;
import com.sseomple.domain.user.service.UserSessions;

@IntegrationTest
class WebSocketConfigTest {

    @LocalServerPort
    int port;
    @Autowired
    SimpMessagingTemplate messagingTemplate;
    @Autowired
    UserRepository users;
    @Autowired
    UserSessions sessions;
    @Autowired
    UserAccounts accounts;

    @Test
    void 서버가_10초_간격의_하트비트를_협상한다() throws Exception {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.initialize();
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setTaskScheduler(scheduler);
        client.setDefaultHeartbeat(new long[] {5_000, 5_000});
        CompletableFuture<long[]> serverHeartbeat = new CompletableFuture<>();

        StompSession session = client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), authenticatedHeaders(),
                new StompSessionHandlerAdapter() {
            @Override
            public void afterConnected(StompSession session, StompHeaders connectedHeaders) {
                serverHeartbeat.complete(connectedHeaders.getHeartbeat());
            }
        }).get(5, TimeUnit.SECONDS);

        assertThat(serverHeartbeat.get(5, TimeUnit.SECONDS)).containsExactly(10_000, 10_000);
        session.disconnect();
        client.stop();
        scheduler.shutdown();
    }

    @Test
    void ws로_연결해_공통_이벤트를_받는다() throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        StompSession session = client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), authenticatedHeaders(),
                new StompSessionHandlerAdapter() {
        }).get(5, TimeUnit.SECONDS);
        BlockingQueue<String> received = new LinkedBlockingQueue<>();
        session.subscribe("/topic/test", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add(new String((byte[]) payload, StandardCharsets.UTF_8));
            }
        });

        // 구독이 등록되기 전에 보낸 메시지는 사라지므로 받을 때까지 다시 보낸다.
        String message = null;
        for (int i = 0; i < 50 && message == null; i++) {
            messagingTemplate.convertAndSend("/topic/test", StompEvent.of("TEST", Map.of("userId", 12)));
            message = received.poll(100, TimeUnit.MILLISECONDS);
        }
        session.disconnect();
        client.stop();

        assertThat(message)
                .contains("\"type\":\"TEST\"", "\"data\":{\"userId\":12}")
                .containsPattern("\"sentAt\":\"\\d{4}-\\d{2}-\\d{2}T[\\d:.]+\\+09:00\"");
    }

    @Test
    void 로그아웃은_같은_로그인의_모든_탭을_닫고_탈퇴는_다른_기기도_닫는다() throws Exception {
        var client = new WebSocketStompClient(new StandardWebSocketClient());
        var headers = authenticatedHeaders();
        var principal = sessions.authenticateBearer(headers.getFirst("Authorization")).orElseThrow();
        var other = new StompHeaders();
        other.add("Authorization", "Bearer " + sessions.open(principal.userId()).accessToken());
        try {
            var tab1 = closedWhenDisconnected(client, headers);
            var tab2 = closedWhenDisconnected(client, headers);
            var device = closedWhenDisconnected(client, other);
            sessions.close(principal);
            assertThat(tab1.get(5, TimeUnit.SECONDS)).isTrue();
            assertThat(tab2.get(5, TimeUnit.SECONDS)).isTrue();
            assertThat(device.isDone()).isFalse();
            accounts.withdraw(principal.userId());
            assertThat(device.get(5, TimeUnit.SECONDS)).isTrue();
        } finally {
            client.stop();
        }
    }

    private CompletableFuture<Boolean> closedWhenDisconnected(WebSocketStompClient client, StompHeaders headers)
            throws Exception {
        var result = new CompletableFuture<Boolean>();
        client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), headers,
                new StompSessionHandlerAdapter() {
                    @Override
                    public void handleTransportError(StompSession session, Throwable exception) {
                        result.complete(true);
                    }
                }).get(5, TimeUnit.SECONDS);
        return result;
    }

    private StompHeaders authenticatedHeaders() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User user = users.saveAndFlush(new User("ws-" + suffix + "@campus.ac.kr", "unused", "campus.ac.kr",
                "테스트대학교", User.Gender.FEMALE, LocalDate.of(2000, 1, 1),
                "ws" + suffix, "컴퓨터", null, null, "bear"));
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + sessions.open(user.getId()).accessToken());
        return headers;
    }
}
