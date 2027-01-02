package com.sseomple.domain.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.sseomple.IntegrationTest;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
@TestPropertySource(properties = "app.email-verification.signup-token-secret="
        + EmailVerificationHttpTest.TEST_SECRET)
class EmailVerificationHttpTest {

    static final String TEST_SECRET = "MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=";

    private static final String SEND_PATH = "/api/v1/auth/email/code";
    private static final String VERIFY_PATH = "/api/v1/auth/email/verify";
    private static final Pattern EMAIL_CODE = Pattern.compile("\\b[0-9]{6}\\b");

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    StringRedisTemplate redis;

    @MockitoBean
    JavaMailSender mail;

    @Test
    void 인증번호를_발송하고_서명된_가입용_토큰을_한_번만_발급한다() throws Exception {
        String address = "Student@campus.ac.kr";
        String code = sendCode("Student@CAMPUS.AC.KR", address);

        HttpResponse<String> response = post(VERIFY_PATH, Map.of("email", address, "code", code));
        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode body = json.readTree(response.body());
        assertThat(body.path("success").asBoolean()).isTrue();

        Claims claims = readToken(body);
        assertThat(claims.getSubject()).isEqualTo(address);
        assertThat(claims.get("schoolDomain")).isEqualTo("campus.ac.kr");
        assertThat(claims.get("purpose")).isEqualTo("signup");
        assertThat(claims.getId()).isNotBlank();
        assertThat(Duration.between(claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant()))
                .isEqualTo(Duration.ofMinutes(10));

        assertError(post(VERIFY_PATH, Map.of("email", address, "code", code)), 400, "EMAIL_CODE_EXPIRED");
    }

    @Test
    void 등록된_예외_도메인의_학교명을_가입용_토큰에_담는다() throws Exception {
        jdbc.update("INSERT INTO university_email_domains (domain, university_name) VALUES (?, ?)",
                "university.example", "시험대학교");
        String address = "student@university.example";
        String code = sendCode(address, address);

        HttpResponse<String> response = post(VERIFY_PATH, Map.of("email", address, "code", code));
        assertThat(response.statusCode()).isEqualTo(200);
        Claims claims = readToken(json.readTree(response.body()));
        assertThat(claims.get("universityName")).isEqualTo("시험대학교");
        assertThat(claims.get("schoolDomain")).isEqualTo("university.example");
    }

    @Test
    void 직접_입력한_학교는_인증번호와_묶고_등록된_학교는_다르게_입력할_수_없다() throws Exception {
        jdbc.update("INSERT INTO university_email_domains (domain, university_name) VALUES (?, ?)",
                "known.ac.kr", "등록대학교");
        var search = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port
                + "/api/v1/auth/email/schools?query=" + java.net.URLEncoder.encode("등록대", StandardCharsets.UTF_8)))
                .GET().build();
        var schools = http.send(search, HttpResponse.BodyHandlers.ofString());
        assertThat(schools.statusCode()).isEqualTo(200);
        assertThat(json.readTree(schools.body()).path("data").get(0).path("domain").asString()).isEqualTo("known.ac.kr");
        assertError(post(SEND_PATH, Map.of("email", "student@known.ac.kr", "school", "다른학교")),
                400, "INVALID_EMAIL_DOMAIN");
        String email = "manual@new.ac.kr";
        assertThat(post(SEND_PATH, Map.of("email", email, "school", "직접입력대")).statusCode()).isEqualTo(200);
        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        var matcher = EMAIL_CODE.matcher(message.getValue().getText());
        assertThat(matcher.find()).isTrue();
        var result = post(VERIFY_PATH, Map.of("email", email, "code", matcher.group()));
        var body = json.readTree(result.body());
        assertThat(readToken(body).get("universityName")).isEqualTo("직접입력대");
        assertThat(body.path("data").path("school").asString()).isEqualTo("직접입력대");
        assertThat(body.path("data").path("profileRequired").asBoolean()).isTrue();
    }

    @Test
    void 미등록_도메인과_잘못된_이메일_형식을_거절한다() throws Exception {
        assertError(post(SEND_PATH, Map.of("email", "student@unregistered.example")), 400,
                "INVALID_EMAIL_DOMAIN");
        assertError(post(SEND_PATH, Map.of("email", "student@campus.ac.kr.example")), 400,
                "INVALID_EMAIL_DOMAIN");
        assertError(post(SEND_PATH, Map.of("email", "student")), 400, "INVALID_INPUT");
        assertError(post(VERIFY_PATH, Map.of("email", "student@campus.ac.kr", "code", "12345")), 400,
                "INVALID_INPUT");
        verifyNoInteractions(mail);
    }

    @Test
    void 재발송을_제한하고_오입력_다섯_번이면_인증번호를_폐기한다() throws Exception {
        String address = "attempts@campus.ac.kr";
        String code = sendCode(address, address);
        assertError(post(SEND_PATH, Map.of("email", address)), 429, "EMAIL_CODE_RATE_LIMITED");

        String incorrect = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            assertError(post(VERIFY_PATH, Map.of("email", address, "code", incorrect)), 400,
                    i == 4 ? "EMAIL_CODE_EXHAUSTED" : "INVALID_VERIFICATION_CODE");
        }
        assertError(post(VERIFY_PATH, Map.of("email", address, "code", code)), 400, "EMAIL_CODE_EXPIRED");
    }

    @Test
    void 다른_주소와_만료된_인증번호는_검증되지_않는다() throws Exception {
        String address = "expiry@campus.ac.kr";
        String code = sendCode(address, address);
        assertError(post(VERIFY_PATH, Map.of("email", "other@campus.ac.kr", "code", code)), 400,
                "EMAIL_CODE_EXPIRED");

        String recipient = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(address.getBytes(StandardCharsets.UTF_8));
        String key = "signup:email:{" + recipient + "}:code";
        assertThat(redis.getExpire(key)).isBetween(1L, 300L);
        assertThat(redis.expire(key, Duration.ZERO)).isTrue();

        assertError(post(VERIFY_PATH, Map.of("email", address, "code", code)), 400, "EMAIL_CODE_EXPIRED");
    }

    @Test
    void 동시_검증_요청_중_하나만_토큰을_받는다() throws Exception {
        String address = "concurrent@campus.ac.kr";
        String code = sendCode(address, address);
        HttpRequest request = request(VERIFY_PATH, Map.of("email", address, "code", code));

        CompletableFuture<HttpResponse<String>> first = http.sendAsync(request,
                HttpResponse.BodyHandlers.ofString());
        CompletableFuture<HttpResponse<String>> second = http.sendAsync(request,
                HttpResponse.BodyHandlers.ofString());

        assertThat(List.of(first.get().statusCode(), second.get().statusCode())).containsExactlyInAnyOrder(200, 400);
    }

    @Test
    void 메일_실패를_반환하고_같은_주소에서_다시_요청할_수_있다() throws Exception {
        String address = "retry@campus.ac.kr";
        doThrow(new MailSendException("test SMTP failure")).doNothing().when(mail)
                .send(any(SimpleMailMessage.class));

        assertError(post(SEND_PATH, Map.of("email", address)), 503, "EMAIL_DELIVERY_FAILED");

        HttpResponse<String> retry = post(SEND_PATH, Map.of("email", address));
        assertThat(retry.statusCode()).isEqualTo(200);
        assertThat(json.readTree(retry.body()).path("data").path("expiresIn").asInt()).isEqualTo(300);
    }

    private String sendCode(String inputAddress, String expectedRecipient) throws Exception {
        HttpResponse<String> response = post(SEND_PATH, Map.of("email", inputAddress));
        assertThat(response.statusCode()).isEqualTo(200);
        JsonNode data = json.readTree(response.body()).path("data");
        assertThat(data.path("expiresIn").asInt()).isEqualTo(300);
        assertThat(data.path("expiresInMs").asLong()).isEqualTo(300_000);
        assertThat(data.path("resendInMs").asLong()).isEqualTo(60_000);
        assertThat(data.has("code")).isFalse();

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly(expectedRecipient);
        Matcher matcher = EMAIL_CODE.matcher(message.getValue().getText());
        assertThat(matcher.find()).isTrue();
        return matcher.group();
    }

    private Claims readToken(JsonNode body) {
        return Jwts.parser()
                .verifyWith(new SecretKeySpec(Base64.getDecoder().decode(TEST_SECRET), "HmacSHA256"))
                .requireIssuer("sseomple")
                .build()
                .parseSignedClaims(body.path("data").path("signupToken").asString())
                .getPayload();
    }

    private HttpResponse<String> post(String path, Map<String, String> payload) throws Exception {
        return http.send(request(path, payload), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest request(String path, Map<String, String> payload) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload)))
                .build();
    }

    private void assertError(HttpResponse<String> response, int status, String errorCode) {
        assertThat(response.statusCode()).isEqualTo(status);
        JsonNode body = json.readTree(response.body());
        assertThat(body.path("success").asBoolean()).isFalse();
        assertThat(body.path("error").path("code").asString()).isEqualTo(errorCode);
    }
}
