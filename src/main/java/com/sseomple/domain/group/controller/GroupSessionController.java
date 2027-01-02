package com.sseomple.domain.group.controller;

import jakarta.validation.constraints.Positive;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.group.dto.GroupSessionResponses.GroupSessionInfo;
import com.sseomple.domain.group.service.GroupSessions;
import com.sseomple.global.response.ApiResponse;
import com.sseomple.global.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/group-sessions")
@RequiredArgsConstructor
public class GroupSessionController {

    private final GroupSessions sessions;

    @GetMapping("/{sessionId}")
    public ApiResponse<GroupSessionInfo> getSession(@AuthenticationPrincipal UserPrincipal user,
            @PathVariable @Positive long sessionId) {
        return ApiResponse.success(sessions.getSession(user.userId(), sessionId));
    }
}
