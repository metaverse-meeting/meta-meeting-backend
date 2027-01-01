package com.sseomple.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.ticket.service.TicketService;
import com.sseomple.domain.user.repository.UserRepository;
import com.sseomple.domain.user.service.SignupTokenIssuer;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class UserAuthHttpTest {

    private static final String AUTH = "/api/v1/auth";
    private static final String ME = "/api/v1/users/me";
    private static final String PASSWORD = "Test-password-482";
    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @LocalServerPort
    int port;

    @Autowired
    SignupTokenIssuer signupTokens;

    @Autowired
    UserRepository users;

    @Autowired
    PasswordEncoder passwords;
    @Autowired
    TicketService tickets;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PlatformTransactionManager transactions;

    @Test
    void 검증된_학교_이메일로_가입하고_내_프로필을_조회하고_수정한다() throws Exception {
        String email = "member@campus.ac.kr";
        String signupToken = verified(email);
        assertThat(data(get("/api/v1/users/nickname-check?nickname=star", null), 200)
                .path("available").asBoolean()).isTrue();

        var registered = post(AUTH + "/signup", signup(signupToken, "star"), null, null);
        long userId = data(registered, 201).path("userId").asLong();
        assertThat(userId).isPositive();
        String storedHash = users.findById(userId).orElseThrow().getPasswordHash();
        assertThat(storedHash).isNotEqualTo(PASSWORD);
        assertThat(passwords.matches(PASSWORD, storedHash)).isTrue();
        assertThat(data(get("/api/v1/users/nickname-check?nickname=STAR", null), 200)
                .path("available").asBoolean()).isFalse();

        assertError(get(ME, null), 401, "INVALID_TOKEN");
        assertError(get(ME, signupToken), 401, "INVALID_TOKEN");
        var session = login("member@CAMPUS.AC.KR", PASSWORD);
        assertThat(session.setCookie()).contains("HttpOnly", "Secure", "SameSite=Strict",
                "Path=/api/v1/auth/reissue", "Max-Age=604800");
        var current = data(get(ME, session.accessToken()), 200);
        assertThat(current.path("userId").asLong()).isEqualTo(userId);
        assertThat(current.path("onboardingCompleted").asBoolean()).isTrue();
        assertThat(current.path("remainingTickets").asInt()).isEqualTo(3);
        assertThat(current.path("profile").path("university").asString()).isEqualTo("테스트대학교");
        assertThat(current.path("profile").has("birthDate")).isFalse();

        var patch = json.writeValueAsString(Map.of("nickname", "star2", "introduction", ""));
        var updated = data(send("PATCH", ME, patch, session.accessToken(), null), 200).path("profile");
        assertThat(updated.path("nickname").asString()).isEqualTo("star2");
        assertThat(updated.path("major").asString()).isEqualTo("컴퓨터");
        assertThat(updated.path("introduction").isNull()).isTrue();
    }

    @Test
    void 가입_제한과_중복을_검증하고_가입에_실패한_토큰은_재시도할_수_있다() throws Exception {
        String underage = verified("underage@campus.ac.kr");
        Map<String, Object> minor = signup(underage, "minor");
        minor.put("birthDate", LocalDate.now(KOREA).minusYears(18).toString());
        assertError(post(AUTH + "/signup", minor, null, null), 403, "UNDERAGE");

        String first = verified("first@campus.ac.kr");
        data(post(AUTH + "/signup", signup(first, "taken"), null, null), 201);
        assertError(post(AUTH + "/signup", signup(first, "replayed"), null, null), 401, "INVALID_TOKEN");
        assertError(post(AUTH + "/signup", signup(verified("first@campus.ac.kr"), "another"), null, null),
                409, "EMAIL_DUPLICATED");

        String second = verified("second@campus.ac.kr");
        assertError(post(AUTH + "/signup", signup(second, "TAKEN"), null, null), 409, "NICKNAME_DUPLICATED");
        data(post(AUTH + "/signup", signup(second, "second"), null, null), 201);
        var secondSession = login("second@campus.ac.kr", PASSWORD);
        assertError(send("PATCH", ME, "{\"nickname\":\"TAKEN\"}", secondSession.accessToken(), null),
                409, "NICKNAME_DUPLICATED");
        assertError(post(AUTH + "/signup", signup(secondSession.accessToken(), "wrong"), null, null),
                401, "INVALID_TOKEN");
    }

    @Test
    void 리프레시_쿠키는_재발급으로_교체되고_로그아웃은_세션을_폐기한다() throws Exception {
        register("logout@campus.ac.kr", "logout");
        assertError(post(AUTH + "/login", Map.of("email", "logout@campus.ac.kr", "password", "wrongpwd"),
                null, null), 401, "INVALID_CREDENTIALS");
        assertError(post(AUTH + "/login", Map.of("email", "missing@campus.ac.kr", "password", "wrongpwd"),
                null, null), 401, "INVALID_CREDENTIALS");

        var initial = login("logout@campus.ac.kr", PASSWORD);
        var renewed = readSession(send("POST", AUTH + "/reissue", null, null, initial.cookie()));
        assertThat(renewed.cookie()).isNotEqualTo(initial.cookie());
        assertThat(renewed.accessToken()).isNotEqualTo(initial.accessToken());
        assertError(send("POST", AUTH + "/reissue", null, null, initial.cookie()), 401, "INVALID_TOKEN");

        var logout = send("POST", AUTH + "/logout", null, renewed.accessToken(), null);
        data(logout, 200);
        assertThat(logout.headers().firstValue("Set-Cookie").orElseThrow()).contains("Max-Age=0");
        assertError(get(ME, renewed.accessToken()), 401, "INVALID_TOKEN");
        assertError(get(ME, initial.accessToken()), 401, "INVALID_TOKEN");
        assertError(send("POST", AUTH + "/reissue", null, null, renewed.cookie()), 401, "INVALID_TOKEN");
    }

    @Test
    void 탈퇴하면_모든_세션이_만료되고_이미_썼던_가입_토큰은_복구되지_않는다() throws Exception {
        String email = "withdraw@campus.ac.kr";
        String signupToken = verified(email);
        data(post(AUTH + "/signup", signup(signupToken, "withdraw"), null, null), 201);
        var first = login(email, PASSWORD);
        var second = login(email, PASSWORD);
        data(send("DELETE", ME, null, first.accessToken(), null), 200);

        assertError(get(ME, first.accessToken()), 401, "INVALID_TOKEN");
        assertError(get(ME, second.accessToken()), 401, "INVALID_TOKEN");
        assertError(send("POST", AUTH + "/reissue", null, null, second.cookie()), 401, "INVALID_TOKEN");
        assertError(post(AUTH + "/signup", signup(signupToken, "withdraw"), null, null), 401, "INVALID_TOKEN");
        data(post(AUTH + "/signup", signup(verified(email), "withdraw"), null, null), 201);
    }

    @Test
    void 동일한_리프레시_쿠키의_동시_요청은_한_번만_성공한다() throws Exception {
        register("parallel@campus.ac.kr", "parallel");
        var session = login("parallel@campus.ac.kr", PASSWORD);
        var request = request("POST", AUTH + "/reissue", null, null, session.cookie());
        var first = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        var second = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());

        assertThat(List.of(first.get(10, TimeUnit.SECONDS).statusCode(),
                second.get(10, TimeUnit.SECONDS).statusCode())).containsExactlyInAnyOrder(200, 401);
    }

    @Test
    void 신청권_차감과_반환을_내_정보와_프로필_수정에서_조회한다() throws Exception {
        var member = registerTicketMember("ticketmain");
        var other = registerTicketMember("ticketother");
        assertThat(remainingTickets(member)).isEqualTo(3);
        tickets.refundTicket(member.userId(), 501L);
        assertThat(remainingTickets(member)).isEqualTo(3);

        tickets.useTicket(member.userId(), 501L);
        tickets.useTicket(member.userId(), 501L);
        tickets.useTicket(other.userId(), 501L);
        assertThat(remainingTickets(member)).isEqualTo(2);
        tickets.useTicket(member.userId(), 502L);
        tickets.useTicket(member.userId(), 503L);
        tickets.useTicket(member.userId(), 503L);
        assertThat(remainingTickets(member)).isZero();
        assertThatThrownBy(() -> tickets.useTicket(member.userId(), 504L))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.NO_TICKET));

        JsonNode updated = data(send("PATCH", ME, "{\"introduction\":\"안녕하세요\"}", member.bearer(), null), 200);
        assertThat(updated.path("remainingTickets").asInt()).isZero();

        tickets.refundTicket(member.userId(), 501L);
        tickets.refundTicket(member.userId(), 501L);
        tickets.useTicket(member.userId(), 501L);
        assertThat(remainingTickets(member)).isEqualTo(1);
        assertThat(remainingTickets(other)).isEqualTo(2);
        tickets.useTicket(member.userId(), 504L);
        assertThat(remainingTickets(member)).isZero();
    }

    @Test
    void 이전_날짜의_신청권_반환은_오늘_잔여량을_늘리지_않는다() throws Exception {
        var member = registerTicketMember("ticketdate");
        LocalDate yesterday = LocalDate.now(KOREA).minusDays(1);
        jdbc.update("INSERT INTO ticket_daily_balances (user_id, ticket_date, used_count) VALUES (?, ?, 1)",
                member.userId(), yesterday);
        jdbc.update("INSERT INTO ticket_usages (user_id, session_id, ticket_date) VALUES (?, ?, ?)",
                member.userId(), 601L, yesterday);
        assertThat(remainingTickets(member)).isEqualTo(3);

        tickets.useTicket(member.userId(), 602L);
        tickets.useTicket(member.userId(), 601L);
        assertThat(remainingTickets(member)).isEqualTo(2);
        tickets.refundTicket(member.userId(), 601L);
        assertThat(remainingTickets(member)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT used_count FROM ticket_daily_balances WHERE user_id = ? AND ticket_date = ?",
                Integer.class, member.userId(), yesterday)).isZero();
    }

    @Test
    void 동시_차감은_한도를_지키고_동시_반환은_한_번만_반영한다() throws Exception {
        var member = registerTicketMember("ticketrace");
        Callable<Boolean> sameSession = () -> tryTicket(member.userId(), 701L);
        assertThat(concurrently(List.of(sameSession, sameSession))).containsExactly(true, true);
        assertThat(remainingTickets(member)).isEqualTo(2);

        List<Callable<Boolean>> attempts = List.of(
                () -> tryTicket(member.userId(), 702L), () -> tryTicket(member.userId(), 703L),
                () -> tryTicket(member.userId(), 704L), () -> tryTicket(member.userId(), 705L));
        assertThat(concurrently(attempts)).containsExactlyInAnyOrder(true, true, false, false);
        assertThat(remainingTickets(member)).isZero();

        Callable<Void> refund = () -> {
            tickets.refundTicket(member.userId(), 701L);
            return null;
        };
        concurrently(List.of(refund, refund));
        assertThat(remainingTickets(member)).isEqualTo(1);
    }

    @Test
    void 그룹_시작_트랜잭션이_실패하면_이전_참가자의_차감도_롤백된다() throws Exception {
        var first = registerTicketMember("ticketfirst");
        var last = registerTicketMember("ticketlast");
        tickets.useTicket(last.userId(), 801L);
        tickets.useTicket(last.userId(), 802L);
        tickets.useTicket(last.userId(), 803L);

        var groupTransaction = new TransactionTemplate(transactions);
        assertThatThrownBy(() -> groupTransaction.executeWithoutResult(status -> {
            tickets.useTicket(first.userId(), 804L);
            tickets.useTicket(last.userId(), 804L);
        })).isInstanceOfSatisfying(BusinessException.class, error ->
                assertThat(error.getErrorCode()).isEqualTo(ErrorCode.NO_TICKET));

        assertThat(remainingTickets(first)).isEqualTo(3);
        assertThat(remainingTickets(last)).isZero();
        tickets.useTicket(first.userId(), 804L);
        assertThat(remainingTickets(first)).isEqualTo(2);
    }

    private TicketMember registerTicketMember(String nickname) throws Exception {
        String email = nickname + "@campus.ac.kr";
        long userId = data(post(AUTH + "/signup", signup(verified(email), nickname), null, null), 201)
                .path("userId").asLong();
        return new TicketMember(userId, login(email, PASSWORD).accessToken());
    }

    private int remainingTickets(TicketMember member) throws Exception {
        return data(get(ME, member.bearer()), 200).path("remainingTickets").asInt();
    }

    private boolean tryTicket(Long userId, Long sessionId) {
        try {
            tickets.useTicket(userId, sessionId);
            return true;
        } catch (BusinessException e) {
            assertThat(e.getErrorCode()).isEqualTo(ErrorCode.NO_TICKET);
            return false;
        }
    }

    private static <T> List<T> concurrently(List<Callable<T>> tasks) throws Exception {
        try (var executor = Executors.newFixedThreadPool(tasks.size())) {
            var results = executor.invokeAll(tasks, 15, TimeUnit.SECONDS);
            List<T> values = new ArrayList<>();
            for (var result : results) {
                values.add(result.get());
            }
            return values;
        }
    }

    private record TicketMember(Long userId, String bearer) {
    }

    private void register(String email, String nickname) throws Exception {
        data(post(AUTH + "/signup", signup(verified(email), nickname), null, null), 201);
    }

    private String verified(String email) {
        return signupTokens.issue(email, "campus.ac.kr", Optional.of("테스트대학교"));
    }

    private Map<String, Object> signup(String token, String nickname) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("signupToken", token);
        payload.put("password", PASSWORD);
        payload.put("nickname", nickname);
        payload.put("gender", "FEMALE");
        payload.put("birthDate", LocalDate.now(KOREA).minusYears(21).toString());
        payload.put("major", "컴퓨터");
        payload.put("mbti", "ENFP");
        payload.put("introduction", "안녕하세요");
        payload.put("avatarCode", "bear");
        return payload;
    }

    private Session login(String email, String password) throws Exception {
        return readSession(post(AUTH + "/login", Map.of("email", email, "password", password), null, null));
    }

    private Session readSession(HttpResponse<String> response) {
        JsonNode result = data(response, 200);
        assertThat(result.has("refreshToken")).isFalse();
        String accessToken = result.path("accessToken").asString();
        assertThat(accessToken).isNotBlank();
        String setCookie = response.headers().firstValue("Set-Cookie").orElseThrow();
        return new Session(accessToken, setCookie.split(";", 2)[0], setCookie);
    }

    private JsonNode data(HttpResponse<String> response, int expectedStatus) {
        assertThat(response.statusCode()).isEqualTo(expectedStatus);
        var body = json.readTree(response.body());
        assertThat(body.path("success").asBoolean()).isTrue();
        return body.path("data");
    }

    private void assertError(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(json.readTree(response.body()).path("error").path("code").asString()).isEqualTo(code);
    }

    private HttpResponse<String> post(String path, Map<String, ?> payload, String bearer, String cookie)
            throws Exception {
        return send("POST", path, json.writeValueAsString(payload), bearer, cookie);
    }

    private HttpResponse<String> get(String path, String bearer) throws Exception {
        return send("GET", path, null, bearer, null);
    }

    private HttpResponse<String> send(String method, String path, String payload, String bearer, String cookie)
            throws Exception {
        return http.send(request(method, path, payload, bearer, cookie), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest request(String method, String path, String payload, String bearer, String cookie) {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        if (cookie != null) {
            builder.header("Cookie", cookie);
        }
        if (payload == null) {
            return builder.method(method, HttpRequest.BodyPublishers.noBody()).build();
        }
        return builder.header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(payload)).build();
    }

    private record Session(String accessToken, String cookie, String setCookie) {
    }
}
