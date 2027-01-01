package com.sseomple.domain.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Statement;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.SubscribableChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.user.service.SignupTokenIssuer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class EventEntryHttpTest {

    private static final String CURRENT = "/api/v1/events/current";
    private static final String VERIFY = "/api/v1/invitations/verify";
    private static final String ENTRY = CURRENT + "/entry";
    private static final String PASSWORD = "Event-test-482";

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private final List<Long> eventIds = new ArrayList<>();

    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    SignupTokenIssuer signupTokens;
    @Autowired
    @Qualifier("clientInboundChannel")
    SubscribableChannel inbound;

    @AfterEach
    void clearSchedule() {
        for (Long eventId : eventIds) {
            jdbc.update("DELETE FROM events WHERE id = ?", eventId);
        }
    }

    @Test
    void 현재_이벤트를_우선하고_없으면_가장_가까운_예정_이벤트를_조회한다() throws Exception {
        assertError(getCurrent(), 404, "NOT_FOUND");
        event("종료 행사", -60, -30);
        event("다다음 행사", 120, 160);
        long upcoming = event("예정 행사", 30, 90, "hufs");
        JsonNode next = data(getCurrent(), 200);
        assertThat(next.path("eventId").asLong()).isEqualTo(upcoming);
        assertThat(next.path("status").asString()).isEqualTo("UPCOMING");

        long current = event("운영 중 행사", -20, 20, "hufs", "erica");
        JsonNode open = data(getCurrent(), 200);
        assertThat(open.path("eventId").asLong()).isEqualTo(current);
        assertThat(open.path("status").asString()).isEqualTo("OPEN");
        OffsetDateTime startsAt = OffsetDateTime.parse(open.path("startsAt").asString());
        assertThat(startsAt.getOffset()).isEqualTo(ZoneOffset.ofHours(9));
        assertThat(startsAt).isBetween(OffsetDateTime.now().minusMinutes(21), OffsetDateTime.now().minusMinutes(19));
        assertThat(open.path("openCampusKeys").toString()).isEqualTo("[\"erica\",\"hufs\"]");
    }

    @Test
    void 가입_전_코드를_확인하고_이벤트가_열리면_계정당_한_코드만_등록한다() throws Exception {
        long upcoming = event("예정 행사", 30, 90);
        invite(upcoming, "UPCOMING24");
        long expired = event("종료 행사", -60, -30);
        invite(expired, "EXPIRED24");

        assertThat(data(post(VERIFY, Map.of("code", "upcoming24"), null), 200)
                .path("eventId").asLong()).isEqualTo(upcoming);
        assertError(post(VERIFY, Map.of("code", "EXPIRED24"), null), 400, "INVALID_INVITE_CODE");
        assertError(post(VERIFY, Map.of("code", "MISSING24"), null), 400, "INVALID_INVITE_CODE");
        assertError(post(VERIFY, Map.of("code", "invalid!"), null), 400, "INVALID_INPUT");
        assertError(post(ENTRY, Map.of("code", "UPCOMING24"), null), 401, "INVALID_TOKEN");

        String first = login("inviter");
        String second = login("another");
        assertError(post(ENTRY, Map.of("code", "UPCOMING24"), first), 403, "EVENT_NOT_OPEN");

        long active = event("현재 행사", -5, 20);
        invite(active, "FIRSTCODE24");
        invite(active, "OTHERCODE24");
        assertError(post(ENTRY, Map.of("code", "UPCOMING24"), first), 400, "INVALID_INVITE_CODE");

        var code = Map.of("code", "firstcode24");
        assertThat(data(post(ENTRY, code, first), 200).path("eventId").asLong()).isEqualTo(active);
        data(post(ENTRY, code, first), 200);
        assertError(post(ENTRY, code, second), 400, "INVALID_INVITE_CODE");
        assertError(post(ENTRY, Map.of("code", "OTHERCODE24"), first), 400, "INVALID_INVITE_CODE");
        assertError(post(VERIFY, code, null), 400, "INVALID_INVITE_CODE");

        data(http.send(request("DELETE", "/api/v1/users/me", null, first),
                HttpResponse.BodyHandlers.ofString()), 200);
        assertError(post(ENTRY, code, second), 400, "INVALID_INVITE_CODE");
        data(post(ENTRY, Map.of("code", "OTHERCODE24"), second), 200);
    }

    @Test
    void 동시_등록에서도_코드와_계정이_각각_이벤트에_한_번만_연결된다() throws Exception {
        long active = event("현재 행사", -5, 15);
        invite(active, "PARALLEL24");
        invite(active, "NEWCODE124");
        invite(active, "NEWCODE224");

        assertSingleRegistration("PARALLEL24", login("raceone"), "PARALLEL24", login("racetwo"));
        String sameAccount = login("raceowner");
        assertSingleRegistration("NEWCODE124", sameAccount, "NEWCODE224", sameAccount);
    }

    @Test
    void 공간_입장은_초대_등록과_행사_시간과_캠퍼스_개방_여부를_검사한다() throws Exception {
        long active = event("현재 행사", -20, 20, "hufs");
        invite(active, "SPACECODE24");
        String bearer = login("spaceuser");
        var stomp = new WebSocketStompClient(new StandardWebSocketClient());
        var connect = new StompHeaders();
        connect.add("Authorization", "Bearer " + bearer);
        BlockingQueue<String> accepted = new LinkedBlockingQueue<>();
        MessageHandler observer = message -> {
            String destination = SimpMessageHeaderAccessor.getDestination(message.getHeaders());
            if (destination != null && destination.startsWith("/app/spaces/")) {
                accepted.add(destination);
            }
        };
        inbound.subscribe(observer);

        try {
            var session = stomp.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(),
                    connect, new StompSessionHandlerAdapter() { }).get(5, TimeUnit.SECONDS);
            try {
                BlockingQueue<String> errors = new LinkedBlockingQueue<>();
                session.subscribe("/user/queue/errors", new StompFrameHandler() {
                    @Override
                    public Type getPayloadType(StompHeaders headers) {
                        return byte[].class;
                    }

                    @Override
                    public void handleFrame(StompHeaders headers, Object payload) {
                        var jsonPayload = json.readTree((byte[]) payload);
                        if ("ERROR".equals(jsonPayload.path("type").asString())
                                && jsonPayload.path("sentAt").isString()) {
                            errors.add(jsonPayload.path("data").path("code").asString());
                        }
                    }
                });
                assertStompError(session, errors, "plaza", "NOT_INVITED");
                assertThat(accepted).isEmpty();

                data(post(ENTRY, Map.of("code", "SPACECODE24"), bearer), 200);
                sendEntry(session, "plaza");
                assertThat(accepted.poll(3, TimeUnit.SECONDS)).isEqualTo("/app/spaces/plaza/enter");
                sendEntry(session, "hufs");
                assertThat(accepted.poll(3, TimeUnit.SECONDS)).isEqualTo("/app/spaces/hufs/enter");
                assertStompError(session, errors, "inu", "CAMPUS_NOT_AVAILABLE");

                jdbc.update("""
                        UPDATE events SET ends_at = TIMESTAMPADD(MINUTE, -1, TIMESTAMPADD(HOUR, 9, UTC_TIMESTAMP(6)))
                        WHERE id = ?
                        """, active);
                assertStompError(session, errors, "plaza", "EVENT_NOT_OPEN");
            } finally {
                session.disconnect();
            }
        } finally {
            stomp.stop();
            inbound.unsubscribe(observer);
        }
    }

    private long event(String name, int startMinutes, int endMinutes, String... campuses) {
        var keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO events (name, starts_at, ends_at)
                    VALUES (?, TIMESTAMPADD(MINUTE, ?, TIMESTAMPADD(HOUR, 9, UTC_TIMESTAMP(6))),
                               TIMESTAMPADD(MINUTE, ?, TIMESTAMPADD(HOUR, 9, UTC_TIMESTAMP(6))))
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, name);
            statement.setInt(2, startMinutes);
            statement.setInt(3, endMinutes);
            return statement;
        }, keys);
        long id = keys.getKey().longValue();
        eventIds.add(id);
        for (String campus : campuses) {
            jdbc.update("INSERT INTO event_open_campuses (event_id, campus_key) VALUES (?, ?)", id, campus);
        }
        return id;
    }

    private void invite(long eventId, String code) {
        jdbc.update("INSERT INTO event_invitation_codes (event_id, code_hash) VALUES (?, SHA2(?, 256))", eventId, code);
    }

    private String login(String nickname) throws Exception {
        String email = nickname + "@campus.ac.kr";
        String signup = signupTokens.issue(email, "campus.ac.kr", Optional.of("테스트대학교"));
        data(post("/api/v1/auth/signup", Map.of(
                "signupToken", signup, "password", PASSWORD, "nickname", nickname, "gender", "MALE",
                "birthDate", "2000-01-01", "major", "컴퓨터", "avatarCode", "bear"), null), 201);
        return data(post("/api/v1/auth/login", Map.of("email", email, "password", PASSWORD), null), 200)
                .path("accessToken").asString();
    }

    private void assertSingleRegistration(String firstCode, String firstToken, String secondCode, String secondToken)
            throws Exception {
        var first = http.sendAsync(request("POST", ENTRY, Map.of("code", firstCode), firstToken),
                HttpResponse.BodyHandlers.ofString());
        var second = http.sendAsync(request("POST", ENTRY, Map.of("code", secondCode), secondToken),
                HttpResponse.BodyHandlers.ofString());
        var firstResult = first.get(10, TimeUnit.SECONDS);
        var secondResult = second.get(10, TimeUnit.SECONDS);
        assertThat(List.of(firstResult.statusCode(), secondResult.statusCode())).containsExactlyInAnyOrder(200, 400);
        assertError(firstResult.statusCode() == 400 ? firstResult : secondResult, 400, "INVALID_INVITE_CODE");
    }

    private static void assertStompError(StompSession session, BlockingQueue<String> errors, String space, String code)
            throws Exception {
        for (int i = 0; i < 20; i++) {
            sendEntry(session, space);
            if (code.equals(errors.poll(150, TimeUnit.MILLISECONDS))) {
                return;
            }
        }
        throw new AssertionError("요청한 공간 입장 오류를 받지 못했습니다: " + code);
    }

    private static void sendEntry(StompSession session, String space) {
        session.send("/app/spaces/" + space + "/enter", "{}".getBytes(StandardCharsets.UTF_8));
    }

    private HttpResponse<String> getCurrent() throws Exception {
        return http.send(request("GET", CURRENT, null, null), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, Map<String, ?> body, String bearer) throws Exception {
        return http.send(request("POST", path, body, bearer), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest request(String method, String path, Map<String, ?> body, String bearer) {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        if (body == null) {
            return builder.method(method, HttpRequest.BodyPublishers.noBody()).build();
        }
        return builder.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
    }

    private JsonNode data(HttpResponse<String> response, int status) {
        assertThat(response.statusCode()).isEqualTo(status);
        var envelope = json.readTree(response.body());
        assertThat(envelope.path("success").asBoolean()).isTrue();
        return envelope.path("data");
    }

    private void assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(json.readTree(response.body()).path("error").path("code").asString()).isEqualTo(code);
    }
}
