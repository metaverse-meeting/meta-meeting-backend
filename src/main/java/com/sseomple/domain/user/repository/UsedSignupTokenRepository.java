package com.sseomple.domain.user.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import lombok.RequiredArgsConstructor;

@Repository
@RequiredArgsConstructor
public class UsedSignupTokenRepository {

    private final JdbcTemplate jdbc;

    /** 회원 저장과 같은 트랜잭션에서 호출해 가입 실패 시 사용 처리도 롤백한다. */
    public boolean consume(String tokenId) {
        try {
            jdbc.update("INSERT INTO used_signup_tokens (id) VALUES (?)", tokenId);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }
}
