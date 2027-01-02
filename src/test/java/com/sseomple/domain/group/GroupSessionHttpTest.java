package com.sseomple.domain.group;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.group.service.GroupSessionStarter;
import com.sseomple.domain.user.service.SignupTokenIssuer;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class GroupSessionHttpTest {

    private static final String ROOMS = "/api/v1/group-sessions/";
    private static final String PASSWORD = "Group-test-482";

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private final List<Long> memberIds = new ArrayList<>();
    private final List<String> memberTokens = new ArrayList<>();

    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    SignupTokenIssuer signupTokens;
    @Autowired
    GroupSessionStarter starter;

    private String outsiderToken;
    private Long sessionId;

    private long eventId;

    @BeforeEach
    void startRoom() throws Exception {
        jdbc.update("""
                INSERT INTO events (name, starts_at, ends_at)
                VALUES ('GroupSessionHttpTest', NOW(6), TIMESTAMPADD(HOUR, 1, NOW(6)))
                """);
        eventId = jdbc.queryForObject("SELECT id FROM events WHERE name = 'GroupSessionHttpTest'", Long.class);
        for (int i = 1; i <= 4; i++) {
            memberIds.add(signup("talk" + i, i == 1 ? "ISFJ" : null));
            memberTokens.add(login("talk" + i));
        }
        signup("roomGuest", null);
        outsiderToken = login("roomGuest");
        sessionId = starter.startSession(eventId, 7L, memberIds);
    }

    @AfterEach
    void clear() {
        jdbc.update("DELETE FROM group_sessions");
        jdbc.update("DELETE FROM events WHERE id = ?", eventId);
        jdbc.update("DELETE FROM users WHERE nickname LIKE 'talk_' OR nickname = 'roomGuest'");
    }

    @Test
    void 참가자_네_명이_같은_방_상태를_조회한다() throws Exception {
        for (String token : memberTokens) {
            JsonNode room = data(get(ROOMS + sessionId, token), 200);

            assertThat(room.path("sessionId").asLong()).isEqualTo(sessionId);
            assertThat(room.path("campus").path("campusId").asLong()).isEqualTo(7);
            assertThat(room.path("stage").asString()).isEqualTo("INTRO");
            assertThat(room.path("round").asInt(-1)).isZero();
            OffsetDateTime endsAt = OffsetDateTime.parse(room.path("stageEndsAt").asString());
            assertThat(endsAt.getOffset()).isEqualTo(ZoneOffset.ofHours(9));
            assertThat(endsAt).isBetween(OffsetDateTime.now(), OffsetDateTime.now().plusSeconds(121));
            assertThat(userIds(room)).containsExactlyElementsOf(memberIds);

            JsonNode first = room.path("members").get(0);
            assertThat(first.propertyNames()).containsExactlyInAnyOrder("userId", "nickname", "avatarCode",
                    "university", "major", "age", "mbti", "introduction");
            assertThat(first.path("nickname").asString()).isEqualTo("talk1");
            assertThat(first.path("mbti").asString()).isEqualTo("ISFJ");
            assertThat(room.path("members").get(1).path("mbti").isNull()).isTrue();
        }
    }

    @Test
    void 생년월일이_없는_학교_인증_회원은_입력한_만_나이로_표시한다() throws Exception {
        jdbc.update("UPDATE users SET password_hash = NULL, birth_date = NULL, reported_age = 23 WHERE id = ?",
                memberIds.getFirst());
        var member = data(get(ROOMS + sessionId, memberTokens.getFirst()), 200).path("members").get(0);
        assertThat(member.path("age").asInt()).isEqualTo(23);
        assertThat(member.has("gender")).isFalse();
        assertThat(member.has("email")).isFalse();
    }

    @Test
    void 참가자가_아니거나_없는_방이면_조회할_수_없다() throws Exception {
        assertError(get(ROOMS + sessionId, outsiderToken), 403, "NOT_SESSION_MEMBER");
        assertError(get(ROOMS + Long.MAX_VALUE, outsiderToken), 404, "NOT_FOUND");
        assertError(get(ROOMS + "abc", outsiderToken), 400, "INVALID_INPUT");
        assertError(get(ROOMS + "0", outsiderToken), 400, "INVALID_INPUT");
        assertError(get(ROOMS + sessionId, null), 401, "INVALID_TOKEN");
    }

    @Test
    void 한_명이_탈퇴해도_남은_참가자는_조회할_수_있다() throws Exception {
        jdbc.update("DELETE FROM users WHERE id = ?", memberIds.get(3));

        JsonNode room = data(get(ROOMS + sessionId, memberTokens.get(0)), 200);
        assertThat(userIds(room)).containsExactlyElementsOf(memberIds.subList(0, 3));
    }

    @Test
    void 끝난_방은_단계_종료_시각이_비어_있다() throws Exception {
        jdbc.update("UPDATE group_sessions SET stage = 'ENDED', stage_ends_at = NULL WHERE id = ?", sessionId);

        JsonNode room = data(get(ROOMS + sessionId, memberTokens.get(0)), 200);
        assertThat(room.path("stage").asString()).isEqualTo("ENDED");
        assertThat(room.path("stageEndsAt").isNull()).isTrue();
    }

    private static List<Long> userIds(JsonNode room) {
        List<Long> ids = new ArrayList<>();
        for (JsonNode member : room.path("members")) {
            ids.add(member.path("userId").asLong());
        }
        return ids;
    }

    private Long signup(String nickname, String mbti) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of(
                "signupToken", signupTokens.issue(nickname + "@campus.ac.kr", "campus.ac.kr", Optional.of("테스트대학교")),
                "password", PASSWORD, "nickname", nickname, "gender", "FEMALE",
                "birthDate", "2000-01-01", "major", "컴퓨터", "avatarCode", "bear"));
        body.put("mbti", mbti);
        return data(post("/api/v1/auth/signup", body), 201).path("userId").asLong();
    }

    private String login(String nickname) throws Exception {
        return data(post("/api/v1/auth/login", Map.of("email", nickname + "@campus.ac.kr", "password", PASSWORD)), 200)
                .path("accessToken").asString();
    }

    private HttpResponse<String> get(String path, String bearer) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path)).GET();
        if (bearer != null) {
            request.header("Authorization", "Bearer " + bearer);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, Map<String, ?> body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private JsonNode data(HttpResponse<String> response, int status) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        JsonNode envelope = json.readTree(response.body());
        assertThat(envelope.path("success").asBoolean()).isTrue();
        return envelope.path("data");
    }

    private void assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        assertThat(json.readTree(response.body()).path("error").path("code").asString()).isEqualTo(code);
    }
}
