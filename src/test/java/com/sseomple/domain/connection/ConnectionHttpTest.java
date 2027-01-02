package com.sseomple.domain.connection;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.connection.repository.ConnectionRecords;
import com.sseomple.domain.connection.service.ConnectionStarter;
import com.sseomple.domain.user.dto.UserRequests.Login;
import com.sseomple.domain.user.dto.UserRequests.Signup;
import com.sseomple.domain.user.entity.User.Gender;
import com.sseomple.domain.user.service.SignupTokenIssuer;
import com.sseomple.domain.user.service.UserAccounts;
import com.sseomple.global.websocket.StompEvent;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ConnectionHttpTest {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final String CONNECTIONS = "/api/v1/connections";
    private static final String NOTIFICATIONS = "/queue/notifications";

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private final List<Long> eventIds = new ArrayList<>();

    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    ConnectionStarter starter;
    @Autowired
    ConnectionRecords records;
    @Autowired
    SimpMessagingTemplate messaging;
    @Autowired
    SignupTokenIssuer signupTokens;
    @Autowired
    UserAccounts accounts;

    private Member first;
    private Member second;
    private Member outsider;
    private final List<Member> members = new ArrayList<>();

    @BeforeAll
    void createMembers() {
        first = createMember("connectone");
        second = createMember("connecttwo");
        outsider = createMember("connectother");
    }

    @AfterEach
    void clearEvents() {
        for (long eventId : eventIds) {
            jdbc.update("DELETE FROM events WHERE id = ?", eventId);
        }
        eventIds.clear();
    }

    @AfterAll
    void clearMembers() {
        members.forEach(member -> accounts.withdraw(member.id()));
    }

    @Test
    void 상호_동의_전에는_숨기고_완료_후_본인에게_상대_ID만_공개한다() throws Exception {
        long pairId = 8101L;
        long eventId = createEvent();
        OffsetDateTime startedAt = OffsetDateTime.now(KOREA);
        OffsetDateTime deadline = starter.startDecision(pairId, eventId, first.id(), second.id());
        assertThat(deadline).isBetween(startedAt.plusSeconds(59), startedAt.plusSeconds(62));
        assertThat(starter.startDecision(pairId, eventId, second.id(), first.id())).isEqualTo(deadline);

        try (var firstAlerts = subscribe(first); var secondAlerts = subscribe(second); var outsiderAlerts = subscribe(outsider)) {
            assertError(sendDecision(pairId, null, yes("anonymous")), 401, "INVALID_TOKEN");
            assertError(sendDecision(pairId, outsider, yes("outsider")), 403, "NOT_SESSION_MEMBER");
            assertError(sendDecision(pairId, first, Map.of("connect", true)), 400, "INVALID_INPUT");

            assertThat(data(sendDecision(pairId, first, yes("@first.insta"))).isNull()).isTrue();
            assertThat(connections(first).isEmpty()).isTrue();
            assertThat(connections(second).isEmpty()).isTrue();
            assertThat(firstAlerts.messages().poll(150, TimeUnit.MILLISECONDS)).isNull();
            assertError(sendDecision(pairId, first, yes("different")), 409, "STAGE_CLOSED");

            data(sendDecision(pairId, second, yes("second_insta")));
            JsonNode fromFirst = receive(firstAlerts);
            assertThat(fromFirst.path("connected").asBoolean()).isTrue();
            assertThat(fromFirst.path("instagramId").asString()).isEqualTo("second_insta");
            assertThat(receive(secondAlerts).path("instagramId").asString()).isEqualTo("first.insta");
            assertThat(outsiderAlerts.messages().poll(250, TimeUnit.MILLISECONDS)).isNull();

            JsonNode firstList = connections(first);
            assertThat(firstList.size()).isEqualTo(1);
            JsonNode partner = firstList.get(0);
            assertThat(partner.path("instagramId").asString()).isEqualTo("second_insta");
            assertThat(partner.path("nickname").asString()).isEqualTo("connecttwo");
            assertThat(partner.path("avatarCode").asString()).isEqualTo("bear");
            assertThat(partner.path("expiresAt")).isEqualTo(fromFirst.path("expiresAt"));
            assertThat(OffsetDateTime.parse(partner.path("expiresAt").asString()))
                    .isEqualTo(eventEndsAt(eventId).plusHours(24));
            assertThat(connections(second).get(0).path("instagramId").asString()).isEqualTo("first.insta");
            assertThat(connections(outsider).isEmpty()).isTrue();

            LocalDateTime expiredAt = LocalDateTime.now(KOREA).minusHours(25);
            jdbc.update("UPDATE events SET starts_at = ?, ends_at = ? WHERE id = ?",
                    expiredAt.minusHours(1), expiredAt, eventId);
            assertThat(connections(first).isEmpty()).isTrue();
            assertThat(connections(second).isEmpty()).isTrue();
            records.clearExpiredInstagramIds(LocalDateTime.now(KOREA));
            assertCleared(pairId);
        }
    }

    @Test
    void 거절하면_결과에_이유나_ID를_보내지_않고_입력된_ID를_지운다() throws Exception {
        long pairId = open(8102L);
        try (var firstAlerts = subscribe(first); var secondAlerts = subscribe(second)) {
            data(sendDecision(pairId, first, yes("only_first")));
            assertError(sendDecision(pairId, second, Map.of("connect", false, "instagramId", "unused")),
                    400, "INVALID_INPUT");
            data(sendDecision(pairId, second, Map.of("connect", false)));
            assertThat(receive(firstAlerts)).isEqualTo(json.readTree("{\"connected\":false}"));
            assertThat(receive(secondAlerts)).isEqualTo(json.readTree("{\"connected\":false}"));
            assertThat(connections(first).isEmpty()).isTrue();
            assertThat(connections(second).isEmpty()).isTrue();
            assertCleared(pairId);
        }
    }

    @Test
    void 미응답_마감은_실시간으로_거절과_같은_결과를_보낸다() throws Exception {
        long pairId = open(8103L);
        try (var firstAlerts = subscribe(first); var secondAlerts = subscribe(second)) {
            data(sendDecision(pairId, first, yes("before_timeout")));
            jdbc.update("UPDATE instagram_connection_decisions SET decision_ends_at = ? WHERE pair_id = ?",
                    LocalDateTime.now(KOREA).minusSeconds(1), pairId);
            assertError(sendDecision(pairId, second, yes("too_late")), 409, "STAGE_CLOSED");
            assertThat(receive(firstAlerts)).isEqualTo(json.readTree("{\"connected\":false}"));
            assertThat(receive(secondAlerts)).isEqualTo(json.readTree("{\"connected\":false}"));
            assertThat(connections(first).isEmpty()).isTrue();
            assertCleared(pairId);
        }
    }

    @Test
    void 동시에_같은_참가자가_제출해도_한_번만_받는다() throws Exception {
        long pairId = open(8104L);
        var firstAttempt = http.sendAsync(decisionRequest(pairId, first, yes("first_race")), HttpResponse.BodyHandlers.ofString());
        var secondAttempt = http.sendAsync(decisionRequest(pairId, first, yes("second_race")), HttpResponse.BodyHandlers.ofString());
        var firstResponse = firstAttempt.get(10, TimeUnit.SECONDS);
        var secondResponse = secondAttempt.get(10, TimeUnit.SECONDS);
        assertThat(List.of(firstResponse.statusCode(), secondResponse.statusCode())).containsExactlyInAnyOrder(200, 409);
        data(sendDecision(pairId, second, yes("partner")));
        String expected = firstResponse.statusCode() == 200 ? "first_race" : "second_race";
        assertThat(connections(second).get(0).path("instagramId").asString()).isEqualTo(expected);
        assertError(sendDecision(pairId, second, yes("partner")), 409, "STAGE_CLOSED");
    }

    private long open(long pairId) {
        starter.startDecision(pairId, createEvent(), first.id(), second.id());
        return pairId;
    }

    private long createEvent() {
        var keys = new GeneratedKeyHolder();
        LocalDateTime now = LocalDateTime.now(KOREA);
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(
                    "INSERT INTO events (name, starts_at, ends_at) VALUES ('연결 행사', ?, ?)",
                    Statement.RETURN_GENERATED_KEYS);
            statement.setObject(1, now.minusHours(1));
            statement.setObject(2, now.plusHours(1));
            return statement;
        }, keys);
        long id = keys.getKey().longValue();
        eventIds.add(id);
        return id;
    }

    private OffsetDateTime eventEndsAt(long eventId) {
        return jdbc.queryForObject("SELECT ends_at FROM events WHERE id = ?",
                (result, row) -> result.getObject(1, LocalDateTime.class).atZone(KOREA).toOffsetDateTime(), eventId);
    }

    private void assertCleared(long pairId) {
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM instagram_connection_decisions
                WHERE pair_id = ? AND closed = TRUE
                  AND first_instagram_id IS NULL AND second_instagram_id IS NULL
                """, Integer.class, pairId)).isEqualTo(1);
    }

    private Member createMember(String nickname) {
        String email = nickname + "@campus.ac.kr";
        String password = "Test-connect-482";
        String token = signupTokens.issue(email, "campus.ac.kr", Optional.of("테스트대학교"));
        long id = accounts.signup(new Signup(token, password, nickname, Gender.FEMALE, LocalDate.of(2000, 1, 1),
                "컴퓨터", null, null, "bear")).userId();
        var member = new Member(id, accounts.login(new Login(email, password)).accessToken());
        members.add(member);
        return member;
    }

    private Notifications subscribe(Member member) throws Exception {
        var client = new WebSocketStompClient(new StandardWebSocketClient());
        var headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + member.bearer());
        var session = client.connectAsync("ws://127.0.0.1:" + port + "/ws", new WebSocketHttpHeaders(), headers,
                new StompSessionHandlerAdapter() { }).get(5, TimeUnit.SECONDS);
        BlockingQueue<JsonNode> messages = new LinkedBlockingQueue<>();
        var ready = new CountDownLatch(1);
        session.subscribe("/user" + NOTIFICATIONS, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return byte[].class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                JsonNode event = json.readTree((byte[]) payload);
                if ("TEST_READY".equals(event.path("type").asString())) {
                    ready.countDown();
                }
                if ("CONNECTION_RESULT".equals(event.path("type").asString())) {
                    messages.add(event);
                }
            }
        });
        var notifications = new Notifications(client, session, messages);
        for (int i = 0; i < 40; i++) {
            messaging.convertAndSendToUser(Long.toString(member.id()), NOTIFICATIONS, StompEvent.of("TEST_READY", true));
            if (ready.await(75, TimeUnit.MILLISECONDS)) {
                return notifications;
            }
        }
        notifications.close();
        throw new AssertionError("알림 구독이 등록되지 않았습니다.");
    }

    private JsonNode receive(Notifications notifications) throws InterruptedException {
        JsonNode event = notifications.messages().poll(6, TimeUnit.SECONDS);
        assertThat(event).isNotNull();
        assertThat(event.path("sentAt").isString()).isTrue();
        return event.path("data");
    }

    private JsonNode connections(Member member) throws Exception {
        var request = request(CONNECTIONS, member).GET().build();
        return data(http.send(request, HttpResponse.BodyHandlers.ofString()));
    }

    private HttpResponse<String> sendDecision(long pairId, Member member, Map<String, ?> payload) throws Exception {
        return http.send(decisionRequest(pairId, member, payload), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest decisionRequest(long pairId, Member member, Map<String, ?> payload) {
        return request("/api/v1/pair-sessions/" + pairId + "/decision", member)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload))).build();
    }

    private HttpRequest.Builder request(String path, Member member) {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
        if (member != null) {
            request.header("Authorization", "Bearer " + member.bearer());
        }
        return request;
    }

    private JsonNode data(HttpResponse<String> response) {
        assertThat(response.statusCode()).isEqualTo(200);
        var result = json.readTree(response.body());
        assertThat(result.path("success").asBoolean()).isTrue();
        return result.path("data");
    }

    private void assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(json.readTree(response.body()).path("error").path("code").asString()).isEqualTo(code);
    }

    private static Map<String, Object> yes(String instagramId) {
        return Map.of("connect", true, "instagramId", instagramId);
    }

    private record Member(long id, String bearer) {
    }

    private record Notifications(WebSocketStompClient client, StompSession session, BlockingQueue<JsonNode> messages)
            implements AutoCloseable {
        @Override
        public void close() {
            try {
                session.disconnect();
            } finally {
                client.stop();
            }
        }
    }
}
