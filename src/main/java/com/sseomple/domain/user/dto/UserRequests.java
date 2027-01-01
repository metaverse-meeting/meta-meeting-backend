package com.sseomple.domain.user.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.sseomple.domain.user.entity.User.Gender;

public final class UserRequests {

    public static final String NICKNAME = "\\S{2,12}";
    private static final String MBTI = "[EI][SN][TF][JP]";
    private static final String AVATAR_CODE = "[A-Za-z0-9_-]{1,32}";

    private UserRequests() {
    }

    public record Signup(
            @NotBlank @Size(max = 2048) String signupToken,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Pattern(regexp = NICKNAME) String nickname,
            @NotNull Gender gender,
            @NotNull @Past LocalDate birthDate,
            @NotBlank @Size(max = 50) String major,
            @Pattern(regexp = MBTI) String mbti,
            @Size(max = 100) String introduction,
            @NotBlank @Pattern(regexp = AVATAR_CODE) String avatarCode) {
    }

    public record Login(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password) {
    }

    public record ProfileUpdate(
            @Pattern(regexp = NICKNAME) String nickname,
            @Size(max = 50) @Pattern(regexp = "(?s).*\\S.*") String major,
            @Pattern(regexp = "(?:" + MBTI + ")?") String mbti,
            @Size(max = 100) String introduction,
            @Pattern(regexp = AVATAR_CODE) String avatarCode) {
    }
}
