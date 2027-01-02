package com.sseomple.domain.group.dto;

import java.time.OffsetDateTime;
import java.util.List;

import com.sseomple.domain.group.entity.GroupStage;

public final class GroupSessionResponses {

    private GroupSessionResponses() {
    }

    public record GroupSessionInfo(Long sessionId, Campus campus, GroupStage stage, int round,
            OffsetDateTime stageEndsAt, List<Member> members) {
    }

    public record Campus(Long campusId) {
    }

    public record Member(Long userId, String nickname, String avatarCode, String university, String major, int age,
            String mbti, String introduction) {
    }
}
