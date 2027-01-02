package com.sseomple.domain.user.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.user.entity.UserAuthSession;
import com.sseomple.domain.user.repository.UserAuthSessionRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;
import com.sseomple.global.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserSessions {

    public static final Duration REFRESH_TTL = Duration.ofDays(7);

    private static final String BEARER = "Bearer ";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserAuthSessionRepository sessions;
    private final AccessTokenIssuer tokens;
    private final ApplicationEventPublisher events;

    @Transactional
    public TokenPair open(Long userId) {
        Instant now = Instant.now();
        String refreshToken = newRefreshToken();
        UserAuthSession session = sessions.save(new UserAuthSession(
                UUID.randomUUID().toString(), userId, hash(refreshToken), now.plus(REFRESH_TTL)));
        return tokenPair(session, refreshToken, now);
    }

    @Transactional
    public TokenPair reissue(String oldRefreshToken) {
        if (oldRefreshToken == null || !oldRefreshToken.matches("[A-Za-z0-9_-]{43}")) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        UserAuthSession session = sessions.findByRefreshTokenHash(hash(oldRefreshToken))
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));
        Instant now = Instant.now();
        if (!session.getExpiresAt().isAfter(now)) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        String refreshToken = newRefreshToken();
        session.rotate(hash(refreshToken), now.plus(REFRESH_TTL));
        return tokenPair(session, refreshToken, now);
    }

    public Optional<UserPrincipal> authenticateBearer(String header) {
        if (header == null || !header.regionMatches(true, 0, BEARER, 0, BEARER.length())) {
            return Optional.empty();
        }
        return tokens.read(header.substring(BEARER.length())).filter(this::isActive);
    }

    public boolean isActive(UserPrincipal user) {
        return sessions.existsByIdAndUserIdAndExpiresAtAfter(user.sessionId(), user.userId(), Instant.now());
    }

    @Transactional
    public void close(UserPrincipal principal) {
        sessions.deleteById(principal.sessionId());
        events.publishEvent(new LoggedOut(principal));
    }

    public record LoggedOut(UserPrincipal principal) {
    }

    private TokenPair tokenPair(UserAuthSession session, String refreshToken, Instant now) {
        return new TokenPair(tokens.issue(new UserPrincipal(session.getUserId(), session.getId()), now), refreshToken);
    }

    private static String newRefreshToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("리프레시 토큰 해시를 만들 수 없습니다.", e);
        }
    }

    public record TokenPair(String accessToken, String refreshToken) {
    }
}
