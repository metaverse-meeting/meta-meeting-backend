package com.sseomple.domain.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.sseomple.IntegrationTest;
import com.sseomple.domain.user.dto.UserResponses.Profile;
import com.sseomple.domain.user.service.UserAccounts;

@IntegrationTest
class UserProfilesTest {

    @Autowired
    UserAccounts accounts;
    @Autowired
    JdbcTemplate jdbc;

    @AfterEach
    void clear() {
        jdbc.update("DELETE FROM users WHERE nickname LIKE 'prof_'");
    }

    @Test
    void 여러_회원의_프로필을_한_번에_조회한다() {
        LocalDate birthdayToday = LocalDate.now(ZoneId.of("Asia/Seoul")).minusYears(24);
        long older = user("prof1", birthdayToday, "컴퓨터", "ISFJ", "안녕하세요", "cat");
        long younger = user("prof2", birthdayToday.plusDays(1), "경영", null, null, "bear");

        Map<Long, Profile> profiles = accounts.profiles(List.of(older, younger, Long.MAX_VALUE));

        assertThat(profiles).containsOnlyKeys(older, younger);
        assertThat(profiles.get(older))
                .isEqualTo(new Profile("prof1", "cat", "테스트대학교", "컴퓨터", 24, "ISFJ", "안녕하세요"));
        assertThat(profiles.get(younger))
                .isEqualTo(new Profile("prof2", "bear", "테스트대학교", "경영", 23, null, null));
    }

    private long user(String nickname, LocalDate birthDate, String major, String mbti, String introduction,
            String avatarCode) {
        jdbc.update("""
                INSERT INTO users (email, password_hash, nickname, school_domain, university, gender, birth_date,
                        major, mbti, introduction, avatar_code, created_at, updated_at)
                VALUES (?, 'unused', ?, 'campus.ac.kr', '테스트대학교', 'FEMALE', ?, ?, ?, ?, ?, NOW(6), NOW(6))
                """, nickname + "@campus.ac.kr", nickname, birthDate, major, mbti, introduction, avatarCode);
        return jdbc.queryForObject("SELECT id FROM users WHERE nickname = ?", Long.class, nickname);
    }
}
