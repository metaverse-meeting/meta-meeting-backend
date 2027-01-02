package com.sseomple.domain.report;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.user.entity.User;
import com.sseomple.domain.user.repository.UserRepository;
import com.sseomple.domain.user.service.UserSessions;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ReportIntakeHttpTest {

    private static final String REPORTS = "/api/v1/reports";
    private static final String INQUIRIES = "/api/v1/inquiries";

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private final List<Long> members = new ArrayList<>();

    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    UserRepository users;
    @Autowired
    UserSessions sessions;

    private long reporter;
    private long target;
    private long outsider;
    private String token;

    @BeforeAll
    void createMembers() {
        reporter = member("reporter");
        target = member("reported");
        outsider = member("thirdmember");
        token = sessions.open(reporter).accessToken();
    }

    @AfterEach
    void clearSubmissions() {
        jdbc.update("DELETE FROM reports WHERE reporter_id = ?", reporter);
        jdbc.update("DELETE FROM inquiries WHERE user_id = ?", reporter);
    }

    @AfterAll
    void clearMembers() {
        users.deleteAllById(members);
    }

    @ParameterizedTest
    @CsvSource({"PLAZA_CHAT,9012", "GROUP,501", "PAIR,77"})
    void 신고자는_인증된_회원으로_저장하고_접수_번호만_반환한다(String context, String contextId) throws Exception {
        var request = report(context, contextId);
        request.put("reporterId", outsider);
        request.put("detail", "불쾌한 말을 반복했어요.");
        long id = receipt(post(REPORTS, request, token), "reportId");

        var row = jdbc.queryForMap("SELECT * FROM reports WHERE id = ?", id);
        assertThat(row).containsEntry("reporter_id", reporter)
                .containsEntry("target_user_id", target)
                .containsEntry("context_type", context)
                .containsEntry("context_id", contextId)
                .containsEntry("reason", "HARASSMENT")
                .containsEntry("detail", request.get("detail"));
        assertThat(row.get("created_at")).isNotNull();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM report_whisper_messages WHERE report_id = ?",
                Integer.class, id)).isZero();
    }

    @Test
    void 귓속말은_두_사람의_메시지를_제출_순서대로_저장하고_시각을_한국_시간으로_맞춘다() throws Exception {
        var request = report("WHISPER", "w_81f2");
        request.put("transcript", List.of(
                message(target, "첫 번째", "2027-01-01T15:20:10+09:00"),
                message(reporter, "두 번째", "2027-01-01T06:20:10Z")));
        long id = receipt(post(REPORTS, request, token), "reportId");

        var rows = jdbc.queryForList("""
                SELECT sender_id, content, sent_at FROM report_whisper_messages
                WHERE report_id = ? ORDER BY message_order
                """, id);
        assertThat(rows).hasSize(2);
        assertThat(rows.getFirst()).containsEntry("sender_id", target).containsEntry("content", "첫 번째");
        assertThat(rows.getLast()).containsEntry("sender_id", reporter).containsEntry("content", "두 번째");
        assertThat(rows).allSatisfy(row ->
                assertThat(row.get("sent_at")).isEqualTo(LocalDateTime.of(2027, 1, 1, 15, 20, 10)));
    }

    @Test
    void 제삼자_메시지가_섞이면_신고_접수까지_롤백한다() throws Exception {
        var request = report("WHISPER", "w_81f2");
        request.put("transcript", List.of(
                message(target, "내용", "2027-01-01T15:20:10+09:00"),
                message(outsider, "다른 대화", "2027-01-01T15:20:11+09:00")));
        assertError(post(REPORTS, request, token), 400, "INVALID_INPUT");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM reports WHERE reporter_id = ?",
                Integer.class, reporter)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM report_whisper_messages WHERE sender_id IN (?, ?)",
                Integer.class, target, outsider)).isZero();
    }

    @Test
    void 귓속말_참고_자료는_귓속말_신고에만_필수이고_발신자와_내용과_시각을_검사한다() throws Exception {
        var valid = message(target, "내용", "2027-01-01T15:20:10+09:00");
        var other = report("GROUP", "501");
        other.put("transcript", List.of(valid));
        assertError(post(REPORTS, other, token), 400, "INVALID_INPUT");

        var whisper = report("WHISPER", "w_81f2");
        assertError(post(REPORTS, whisper, token), 400, "INVALID_INPUT");
        for (var invalid : List.of(List.of(), Collections.singletonList(null), Collections.nCopies(101, valid),
                List.of(message(target, " ", "2027-01-01T15:20:10+09:00")),
                List.of(message(target, "가".repeat(301), "2027-01-01T15:20:10+09:00")),
                List.of(message(target, "내용", "invalid")),
                List.of(Map.of("content", "내용", "sentAt", "2027-01-01T15:20:10+09:00")))) {
            whisper.put("transcript", invalid);
            assertError(post(REPORTS, whisper, token), 400, "INVALID_INPUT");
        }
    }

    @Test
    void 본인과_없는_회원과_잘못된_대화는_신고할_수_없다() throws Exception {
        var request = report("PAIR", "77");
        request.put("targetUserId", reporter);
        assertError(post(REPORTS, request, token), 400, "INVALID_INPUT");
        request.put("targetUserId", Long.MAX_VALUE);
        assertError(post(REPORTS, request, token), 404, "NOT_FOUND");
        assertError(post(REPORTS, report("UNSUPPORTED", "77"), token), 400, "INVALID_INPUT");
        assertError(post(REPORTS, report("PAIR", "  "), token), 400, "INVALID_INPUT");
        var blankReason = report("PLAZA_CHAT", "9012");
        blankReason.put("reason", " ");
        assertError(post(REPORTS, blankReason, token), 400, "INVALID_INPUT");
    }

    @Test
    void 문의는_인증_계정과_내용을_저장하고_길이와_공백을_검사한다() throws Exception {
        String content = "신청권은 언제 갱신되나요?";
        long id = receipt(post(INQUIRIES, Map.of("userId", outsider, "content", content), token), "inquiryId");
        assertThat(jdbc.queryForMap("SELECT * FROM inquiries WHERE id = ?", id))
                .containsEntry("user_id", reporter).containsEntry("content", content);
        assertError(post(INQUIRIES, Map.of("content", "   "), token), 400, "INVALID_INPUT");
        assertError(post(INQUIRIES, Map.of("content", "가".repeat(2001)), token), 400, "INVALID_INPUT");
        assertError(post(INQUIRIES, Map.of(), token), 400, "INVALID_INPUT");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM inquiries WHERE user_id = ?",
                Integer.class, reporter)).isOne();
    }

    @Test
    void 신고와_문의는_로그인이_필요하다() throws Exception {
        assertError(post(REPORTS, report("PLAZA_CHAT", "9012"), null), 401, "INVALID_TOKEN");
        assertError(post(INQUIRIES, Map.of("content", "문의합니다."), null), 401, "INVALID_TOKEN");
    }

    private long member(String nickname) {
        User user = users.saveAndFlush(new User(nickname + "@campus.ac.kr", "unused", "campus.ac.kr",
                "테스트대학교", User.Gender.FEMALE, LocalDate.of(2000, 1, 1), nickname, "컴퓨터", null, null, "bear"));
        members.add(user.getId());
        return user.getId();
    }

    private Map<String, Object> report(String context, String contextId) {
        return new HashMap<>(Map.of("targetUserId", target, "context", context, "contextId", contextId,
                "reason", "HARASSMENT"));
    }

    private static Map<String, Object> message(long senderId, String content, String sentAt) {
        return Map.of("senderId", senderId, "content", content, "sentAt", sentAt);
    }

    private HttpResponse<String> post(String path, Map<String, ?> body, String bearer) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        if (bearer != null) {
            request.header("Authorization", "Bearer " + bearer);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private long receipt(HttpResponse<String> response, String key) {
        assertThat(response.statusCode()).isEqualTo(201);
        JsonNode body = json.readTree(response.body());
        assertThat(body.path("success").asBoolean()).isTrue();
        assertThat(body.path("data").size()).isOne();
        long id = body.path("data").path(key).asLong();
        assertThat(id).isPositive();
        return id;
    }

    private void assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(json.readTree(response.body()).path("error").path("code").asString()).isEqualTo(code);
    }
}
