package com.sseomple.domain.user.entity;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.sseomple.global.config.BaseTimeEntity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "users", uniqueConstraints = {
        @UniqueConstraint(name = "uk_users_email", columnNames = "email"),
        @UniqueConstraint(name = "uk_users_nickname", columnNames = "nickname")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(nullable = false, length = 100)
    private String passwordHash;

    @Column(nullable = false, length = 12)
    private String nickname;

    @Column(nullable = false, length = 253)
    private String schoolDomain;

    @Column(nullable = false, length = 253)
    private String university;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private Gender gender;

    @Column(nullable = false)
    private LocalDate birthDate;

    @Column(nullable = false, length = 50)
    private String major;

    @Column(length = 4)
    private String mbti;

    @Column(length = 100)
    private String introduction;

    @Column(nullable = false, length = 32)
    private String avatarCode;

    public User(String email, String passwordHash, String schoolDomain, String university, Gender gender,
            LocalDate birthDate, String nickname, String major, String mbti, String introduction, String avatarCode) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.schoolDomain = schoolDomain;
        this.university = university;
        this.gender = gender;
        this.birthDate = birthDate;
        updateProfile(nickname, major, mbti, introduction, avatarCode);
    }

    public void updateProfile(String nickname, String major, String mbti, String introduction, String avatarCode) {
        this.nickname = nickname;
        this.major = major;
        this.mbti = mbti;
        this.introduction = introduction;
        this.avatarCode = avatarCode;
    }

    public enum Gender {
        FEMALE,
        MALE
    }
}
