package com.sseomple.domain.user.dto;

public final class UserResponses {

    private UserResponses() {
    }

    public record SignupResult(Long userId) {
    }

    public record AccessToken(String accessToken) {
    }

    public record NicknameAvailability(boolean available) {
    }

    public record MyInfo(Long userId, boolean onboardingCompleted, Profile profile, int remainingTickets) {
    }

    public record Profile(String nickname, String avatarCode, String university, String major, int age,
            String mbti, String introduction) {
    }
}
