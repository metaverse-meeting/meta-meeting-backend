package com.sseomple.domain.user.dto;

import com.sseomple.domain.event.entity.EventInvitation.Microphone;

public final class UserResponses {

    private UserResponses() {
    }

    public record SignupResult(Long userId) {
    }

    public record OnboardingResult(String accessToken, Long userId, Long eventId,
            Microphone microphone, boolean canJoinGroup) {
    }

    public record AccessToken(String accessToken) {
    }

    public record NicknameAvailability(boolean available) {
    }

    public record MyInfo(Long userId, boolean onboardingCompleted, MyProfile profile, int remainingTickets) {
    }

    public record Profile(String nickname, String avatarCode, String university, String major, int age,
            String mbti, String introduction) {
    }

    public record MyProfile(String nickname, String avatarCode, String university, String major, int age,
            String mbti, String introduction, String gender, String ideal) {
    }
}
