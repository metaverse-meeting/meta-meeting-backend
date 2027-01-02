package com.sseomple.domain.connection.controller;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.connection.dto.ConnectionView;
import com.sseomple.domain.connection.service.ConnectionDecisions;
import com.sseomple.global.response.ApiResponse;
import com.sseomple.global.security.UserPrincipal;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ConnectionController {

    private final ConnectionDecisions connections;

    @PutMapping("/pair-sessions/{pairId}/decision")
    public ApiResponse<Void> submit(@PathVariable @Positive long pairId,
            @AuthenticationPrincipal UserPrincipal user, @Valid @RequestBody DecisionRequest request) {
        connections.submit(pairId, user.userId(), request.connect(), request.instagramId());
        return ApiResponse.success(null);
    }

    @GetMapping("/connections")
    public ApiResponse<List<ConnectionView>> list(@AuthenticationPrincipal UserPrincipal user) {
        return ApiResponse.success(connections.visibleConnections(user.userId()));
    }

    public record DecisionRequest(@NotNull Boolean connect, @Size(max = 31) String instagramId) {
    }
}
