package com.sseomple.domain.user.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.sseomple.domain.user.service.EmailVerificationService;
import com.sseomple.global.response.ApiResponse;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/auth/email")
@RequiredArgsConstructor
public class EmailVerificationController {

    private final EmailVerificationService verification;

    @PostMapping("/code")
    public ApiResponse<CodeResponse> sendCode(@Valid @RequestBody CodeRequest request) {
        return ApiResponse.success(new CodeResponse(verification.sendCode(request.email())));
    }

    @PostMapping("/verify")
    public ApiResponse<VerifyResponse> verifyCode(@Valid @RequestBody VerifyRequest request) {
        String signupToken = verification.verifyCode(request.email(), request.code());
        return ApiResponse.success(new VerifyResponse(signupToken));
    }

    public record CodeRequest(@NotBlank @Email @Size(max = 254) String email) {
    }

    public record VerifyRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Pattern(regexp = "[0-9]{6}") String code) {
    }

    public record CodeResponse(long expiresIn) {
    }

    public record VerifyResponse(String signupToken) {
    }
}
