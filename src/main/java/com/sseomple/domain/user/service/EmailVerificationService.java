package com.sseomple.domain.user.service;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.sseomple.domain.user.entity.UniversityEmailDomain;
import com.sseomple.domain.user.repository.EmailCodeStore;
import com.sseomple.domain.user.repository.UniversityEmailDomainRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

@Service
public class EmailVerificationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UniversityEmailDomainRepository universityDomains;
    private final EmailCodeStore codes;
    private final SignupTokenIssuer tokens;
    private final JavaMailSender mailSender;
    private final String from;

    public EmailVerificationService(UniversityEmailDomainRepository universityDomains, EmailCodeStore codes,
            SignupTokenIssuer tokens, JavaMailSender mailSender,
            @Value("${app.email-verification.from}") String from) {
        this.universityDomains = universityDomains;
        this.codes = codes;
        this.tokens = tokens;
        this.mailSender = mailSender;
        this.from = from;
    }

    public long sendCode(String email) {
        SchoolEmail schoolEmail = resolve(email);
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        UUID requestId = UUID.randomUUID();
        if (!codes.save(schoolEmail.address(), requestId, tokens.emailCodeHash(schoolEmail.address(), code))) {
            throw new BusinessException(ErrorCode.EMAIL_CODE_RATE_LIMITED);
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(schoolEmail.address());
        message.setSubject("[썸플] 학교 이메일 인증번호");
        message.setText("인증번호는 " + code + "입니다. 5분 안에 입력해 주세요.");
        try {
            mailSender.send(message);
        } catch (MailException e) {
            codes.cancel(schoolEmail.address(), requestId);
            throw new BusinessException(ErrorCode.EMAIL_DELIVERY_FAILED);
        }
        return EmailCodeStore.CODE_TTL.toSeconds();
    }

    public String verifyCode(String email, String code) {
        SchoolEmail schoolEmail = resolve(email);
        if (!codes.verifyAndConsume(schoolEmail.address(), tokens.emailCodeHash(schoolEmail.address(), code))) {
            throw new BusinessException(ErrorCode.INVALID_VERIFICATION_CODE);
        }
        return tokens.issue(schoolEmail.address(), schoolEmail.domain(), schoolEmail.universityName());
    }

    private SchoolEmail resolve(String email) {
        int domainStart = email.lastIndexOf('@') + 1;
        String domain = email.substring(domainStart).toLowerCase(Locale.ROOT);
        Optional<String> university = universityDomains.findById(domain)
                .map(UniversityEmailDomain::getUniversityName);
        if (!domain.endsWith(".ac.kr") && university.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_EMAIL_DOMAIN);
        }
        // 도메인만 정규화하고 학교 메일 서버가 구분할 수 있는 사용자 이름은 그대로 둔다.
        return new SchoolEmail(email.substring(0, domainStart) + domain, domain, university);
    }

    private record SchoolEmail(String address, String domain, Optional<String> universityName) {
    }
}
