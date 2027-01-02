package com.sseomple.domain.user.dto;

import java.time.LocalDate;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.sseomple.domain.event.service.EventAdmissions;
import com.sseomple.domain.user.entity.User.Gender;

public final class UserRequests {

    public static final String NICKNAME = "\\S{2,12}";
    public static final String EVENT_NICKNAME = "\\S[^\\p{Cc}]{0,8}\\S";
    private static final String MBTI = "[EI][SN][TF][JP]";
    private static final String AVATAR_CODE = "[A-Za-z0-9_-]{1,32}";

    private UserRequests() {
    }

    public record Onboarding(
            @NotBlank @Size(max = 2048) String signupToken,
            @Pattern(regexp = EventAdmissions.CODE_PATTERN) String code,
            @Valid OnboardingProfile profile) {
    }

    public record OnboardingProfile(
            @NotBlank @Pattern(regexp = EVENT_NICKNAME) String nickname,
            @NotBlank @Pattern(regexp = "women|men") String gender,
            @NotNull Integer age,
            @NotBlank @Size(max = 30) String major,
            @Pattern(regexp = "(?:" + MBTI + ")?") String mbti,
            @Size(max = 50) String ideal,
            @Size(max = 32) String avatar) {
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
            @Pattern(regexp = EVENT_NICKNAME) String nickname,
            @Size(max = 30) @Pattern(regexp = "(?s).*\\S.*") String major,
            @Pattern(regexp = "(?:" + MBTI + ")?") String mbti,
            @Size(max = 100) String introduction,
            @Size(max = 50) String ideal,
            @Pattern(regexp = AVATAR_CODE) String avatarCode) {
    }
}
