package com.sseomple.domain.question;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.question.service.QuestionCatalog;
import com.sseomple.domain.user.dto.UserRequests.Login;
import com.sseomple.domain.user.dto.UserRequests.Signup;
import com.sseomple.domain.user.entity.User.Gender;
import com.sseomple.domain.user.service.SignupTokenIssuer;
import com.sseomple.domain.user.service.UserAccounts;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BalanceQuestionHttpTest {

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private final List<Long> testQuestions = new ArrayList<>();

    @LocalServerPort
    int port;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    QuestionCatalog questions;
    @Autowired
    SignupTokenIssuer signupTokens;
    @Autowired
    UserAccounts accounts;

    private Long userId;
    private String accessToken;

    @BeforeAll
    void createMember() {
        String email = "questiontest@campus.ac.kr";
        String password = "Test-question-482";
        String token = signupTokens.issue(email, "campus.ac.kr", Optional.of("테스트대학교"));
        var signup = new Signup(token, password, "questiontest", Gender.FEMALE, LocalDate.of(2000, 1, 1),
                "컴퓨터", null, null, "bear");
        userId = accounts.signup(signup).userId();
        accessToken = accounts.login(new Login(email, password)).accessToken();
    }

    @AfterEach
    void clearQuestions() {
        for (Long id : testQuestions) {
            jdbc.update("DELETE FROM balance_questions WHERE id = ?", id);
        }
        testQuestions.clear();
    }

    @AfterAll
    void clearMember() {
        if (userId != null) {
            accounts.withdraw(userId);
        }
    }

    @Test
    void 기본_질문은_썸플_명세의_형식으로_조회된다() throws Exception {
        assertThat(questions.selectableQuestionIds()).contains(21L, 22L, 23L);
        assertThat(data(get("21", accessToken))).isEqualTo(json.readTree("""
                {
                  "questionId": 21,
                  "title": "친구와 함께 여행을 간다면?",
                  "optionA": "맛집과 관광지를 미리 찾아 알차게 여행하기",
                  "optionB": "그날 기분에 따라 새로운 곳을 발견하기",
                  "followUps": ["가장 기억에 남는 여행은?"]
                }
                """));
    }

    @Test
    void 후속_질문은_등록_순서가_아니라_표시_순서로_조회된다() throws Exception {
        long id = insertQuestion();
        insertFollowUp(id, 20, "가장 기억에 남은 것은?");
        insertFollowUp(id, 10, "직접 해 본 적 있나요?");
        JsonNode result = data(get(Long.toString(id), accessToken));
        assertThat(result.path("questionId").asLong()).isEqualTo(id);
        assertThat(result.path("followUps")).isEqualTo(json.readTree("""
                ["직접 해 본 적 있나요?", "가장 기억에 남은 것은?"]
                """));
    }

    @Test
    void 후보에서_제외한_질문도_기존_ID로_조회되고_후속_질문이_없으면_빈_배열이다() throws Exception {
        long id = insertQuestion();
        assertThat(questions.selectableQuestionIds()).contains(id);
        jdbc.update("UPDATE balance_questions SET selectable = FALSE WHERE id = ?", id);
        assertThat(questions.selectableQuestionIds()).doesNotContain(id);
        assertThat(data(get(Long.toString(id), accessToken)).path("followUps")).isEqualTo(json.createArrayNode());
    }

    @Test
    void 로그인과_유효한_질문_ID가_필요하다() throws Exception {
        assertError(get("21", null), 401, "INVALID_TOKEN");
        assertError(get("21", "invalid-token"), 401, "INVALID_TOKEN");
        assertError(get("0", accessToken), 400, "INVALID_INPUT");
        assertError(get("not-a-number", accessToken), 400, "INVALID_INPUT");
        assertError(get(Long.toString(Long.MAX_VALUE), accessToken), 404, "NOT_FOUND");
    }

    private long insertQuestion() {
        var keys = new GeneratedKeyHolder();
        jdbc.update(connection -> connection.prepareStatement("""
                INSERT INTO balance_questions (title, option_a, option_b) VALUES ('준비를 한다면?', '미리', '당일')
                """, Statement.RETURN_GENERATED_KEYS), keys);
        long id = keys.getKey().longValue();
        testQuestions.add(id);
        return id;
    }

    private void insertFollowUp(long id, int order, String prompt) {
        jdbc.update("INSERT INTO balance_question_follow_ups (question_id, display_order, prompt) VALUES (?, ?, ?)",
                id, order, prompt);
    }

    private HttpResponse<String> get(String id, String bearer) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/questions/" + id))
                .timeout(Duration.ofSeconds(10));
        if (bearer != null) {
            request.header("Authorization", "Bearer " + bearer);
        }
        return http.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode data(HttpResponse<String> response) {
        assertThat(response.statusCode()).isEqualTo(200);
        var body = json.readTree(response.body());
        assertThat(body.path("success").asBoolean()).isTrue();
        return body.path("data");
    }

    private void assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(json.readTree(response.body()).path("error").path("code").asString()).isEqualTo(code);
    }
}
