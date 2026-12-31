package com.sseomple.global.websocket;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.Map;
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
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.sseomple.IntegrationTest;

@IntegrationTest
class WebSocketConfigTest {

    @LocalServerPort
    int port;
    @Autowired
    SimpMessagingTemplate messagingTemplate;

    @Test
    void 서버가_10초_간격의_하트비트를_협상한다() throws Exception {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.initialize();
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setTaskScheduler(scheduler);
        client.setDefaultHeartbeat(new long[] {5_000, 5_000});
        CompletableFuture<long[]> serverHeartbeat = new CompletableFuture<>();

        StompSession session = client.connectAsync("ws://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {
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
        StompSession session = client.connectAsync("ws://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {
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
}
