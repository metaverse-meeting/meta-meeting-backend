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

import com.sseomple.domain.user.EmailAddress;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;
import com.sseomple.global.security.JwtSigningKeys;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;

@Component
public class SignupTokenIssuer {

    private static final Duration TOKEN_TTL = Duration.ofMinutes(10);
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final SecretKey signingKey;
    private final SecretKey emailCodeKey;
    private final JwtParser parser;

    public SignupTokenIssuer(@Value("${app.email-verification.signup-token-secret:}") String secret,
            Environment environment) {
        signingKey = JwtSigningKeys.hs256(secret, "SIGNUP_TOKEN_SECRET", environment);
        emailCodeKey = new SecretKeySpec(hmac(signingKey, "sseomple:email-verification-code:v1"), HMAC_ALGORITHM);
        parser = Jwts.parser().verifyWith(signingKey).requireIssuer("sseomple").require("purpose", "signup").build();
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

    public VerifiedEmail verify(String token) {
        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            String email = claims.getSubject();
            String schoolDomain = claims.get("schoolDomain", String.class);
            String tokenId = claims.getId();
            if (email == null || email.lastIndexOf('@') <= 0 || claims.getExpiration() == null || tokenId == null
                    || schoolDomain == null || schoolDomain.isBlank()
                    || !EmailAddress.from(email).domain().equals(schoolDomain)) {
                throw new BusinessException(ErrorCode.INVALID_TOKEN);
            }
            String university = Optional.ofNullable(claims.get("universityName", String.class)).orElse(schoolDomain);
            return new VerifiedEmail(UUID.fromString(tokenId).toString(), email, schoolDomain, university);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
    }

    public record VerifiedEmail(String tokenId, String email, String schoolDomain, String university) {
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
