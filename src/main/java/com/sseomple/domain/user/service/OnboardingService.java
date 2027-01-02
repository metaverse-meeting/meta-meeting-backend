package com.sseomple.domain.user.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.event.dto.EventResponses.Entry;
import com.sseomple.domain.event.service.EventAdmissions;
import com.sseomple.domain.user.dto.UserRequests.Onboarding;
import com.sseomple.domain.user.repository.UsedSignupTokenRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OnboardingService {

    private final SignupTokenIssuer tokens;
    private final UsedSignupTokenRepository usedTokens;
    private final UserAccounts accounts;
    private final EventAdmissions admissions;
    private final UserSessions sessions;

    @Transactional
    public Admission enter(Onboarding request) {
        var email = tokens.verify(request.signupToken());
        if (!usedTokens.consume(email.tokenId())) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        var user = accounts.findOrCreate(email, request.profile());
        if (request.code() != null) {
            admissions.registerCode(user.getId(), request.code());
        }
        Entry entry = admissions.currentEntry(user.getId());
        return new Admission(user.getId(), entry, sessions.open(user.getId()));
    }

    public record Admission(Long userId, Entry entry, UserSessions.TokenPair tokens) {
    }
}
