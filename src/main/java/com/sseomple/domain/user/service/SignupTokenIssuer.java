package com.sseomple.domain.user.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;

@Component
public class SignupTokenIssuer {

    private static final Duration TOKEN_TTL = Duration.ofMinutes(10);
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final SecretKey signingKey;
    private final SecretKey emailCodeKey;

    public SignupTokenIssuer(@Value("${app.email-verification.signup-token-secret:}") String secret,
            Environment environment) {
        if (secret.isBlank()) {
            if (!environment.matchesProfiles("local", "test") || environment.matchesProfiles("dev")) {
                throw new IllegalStateException("SIGNUP_TOKEN_SECRET을 설정해 주세요.");
            }
            signingKey = Jwts.SIG.HS256.key().build();
        } else {
            byte[] keyBytes = Decoders.BASE64.decode(secret);
            if (keyBytes.length < 32) {
                throw new IllegalStateException("SIGNUP_TOKEN_SECRET은 Base64 인코딩 전 32바이트 이상이어야 합니다.");
            }
            signingKey = new SecretKeySpec(keyBytes, HMAC_ALGORITHM);
        }
        emailCodeKey = new SecretKeySpec(hmac(signingKey, "sseomple:email-verification-code:v1"), HMAC_ALGORITHM);
    }

    public String issue(String email, String schoolDomain, Optional<String> universityName) {
        Instant now = Instant.now();
        JwtBuilder token = Jwts.builder()
                .issuer("sseomple")
                .subject(email)
                .id(UUID.randomUUID().toString())
                .claim("purpose", "signup")
                .claim("schoolDomain", schoolDomain)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(TOKEN_TTL)));
        universityName.ifPresent(name -> token.claim("universityName", name));
        return token.signWith(signingKey, Jwts.SIG.HS256).compact();
    }

    public String emailCodeHash(String email, String code) {
        return Base64.getEncoder().encodeToString(hmac(emailCodeKey, email + "\n" + code));
    }

    private static byte[] hmac(SecretKey key, String value) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(key);
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("이메일 인증 코드 해시를 만들 수 없습니다.", e);
        }
    }
}
