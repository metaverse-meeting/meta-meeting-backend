package com.sseomple.domain.user.controller;

import java.time.Duration;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.user.dto.UserRequests.Login;
import com.sseomple.domain.user.dto.UserRequests.Onboarding;
import com.sseomple.domain.user.dto.UserRequests.Signup;
import com.sseomple.domain.user.dto.UserResponses.AccessToken;
import com.sseomple.domain.user.dto.UserResponses.OnboardingResult;
import com.sseomple.domain.user.dto.UserResponses.SignupResult;
import com.sseomple.domain.user.service.OnboardingService;
import com.sseomple.domain.user.service.UserAccounts;
import com.sseomple.domain.user.service.UserSessions;
import com.sseomple.global.response.ApiResponse;
import com.sseomple.global.security.UserPrincipal;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE = "refreshToken";
    private static final String REFRESH_PATH = "/api/v1/auth/reissue";

    private final UserAccounts users;
    private final UserSessions sessions;
    private final OnboardingService onboarding;
    private final boolean secureCookie;

    public AuthController(UserAccounts users, UserSessions sessions, OnboardingService onboarding,
            @Value("${app.authentication.secure-cookie:true}") boolean secureCookie) {
        this.users = users;
        this.sessions = sessions;
        this.onboarding = onboarding;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/onboarding")
    public ResponseEntity<ApiResponse<OnboardingResult>> onboard(@Valid @RequestBody Onboarding request) {
        var admission = onboarding.enter(request);
        var entry = admission.entry();
        var pair = admission.tokens();
        var result = new OnboardingResult(pair.accessToken(), admission.userId(), entry.eventId(),
                entry.microphone(), entry.canJoinGroup());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(pair.refreshToken(), UserSessions.REFRESH_TTL))
                .body(ApiResponse.success(result));
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<SignupResult> signup(@Valid @RequestBody Signup request) {
        return ApiResponse.success(users.signup(request));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AccessToken>> login(@Valid @RequestBody Login request) {
        return tokenResponse(users.login(request));
    }

    @PostMapping("/reissue")
    public ResponseEntity<ApiResponse<AccessToken>> reissue(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        return tokenResponse(sessions.reissue(refreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@AuthenticationPrincipal UserPrincipal user) {
        sessions.close(user);
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO))
                .body(ApiResponse.success(null));
    }

    private ResponseEntity<ApiResponse<AccessToken>> tokenResponse(UserSessions.TokenPair pair) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(pair.refreshToken(), UserSessions.REFRESH_TTL))
                .body(ApiResponse.success(new AccessToken(pair.accessToken())));
    }

    private String refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path(REFRESH_PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
