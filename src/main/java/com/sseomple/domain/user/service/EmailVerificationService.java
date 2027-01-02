package com.sseomple.domain.user.service;

import java.security.SecureRandom;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import com.sseomple.domain.user.EmailAddress;
import com.sseomple.domain.user.entity.UniversityEmailDomain;
import com.sseomple.domain.user.repository.EmailCodeStore;
import com.sseomple.domain.user.repository.UniversityEmailDomainRepository;
import com.sseomple.domain.user.repository.UserRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

@Service
public class EmailVerificationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UniversityEmailDomainRepository universityDomains;
    private final UserRepository users;
    private final EmailCodeStore codes;
    private final SignupTokenIssuer tokens;
    private final JavaMailSender mailSender;
    private final String from;

    public EmailVerificationService(UniversityEmailDomainRepository universityDomains, UserRepository users,
            EmailCodeStore codes, SignupTokenIssuer tokens, JavaMailSender mailSender,
            @Value("${app.email-verification.from}") String from) {
        this.universityDomains = universityDomains;
        this.users = users;
        this.codes = codes;
        this.tokens = tokens;
        this.mailSender = mailSender;
        this.from = from;
    }

    public List<School> schools(String query) {
        return universityDomains.findTop30ByUniversityNameContainingOrderByUniversityNameAscDomainAsc(query.strip())
                .stream().map(row -> new School(row.getUniversityName(), row.getDomain())).toList();
    }

    public record School(String name, String domain) {
    }

    public void sendCode(String email, String school) {
        SchoolEmail schoolEmail = resolve(email);
        String requested = school == null ? "" : school.strip();
        if (!requested.isEmpty() && schoolEmail.universityName().filter(name -> !name.equals(requested)).isPresent()) {
            throw new BusinessException(ErrorCode.INVALID_EMAIL_DOMAIN);
        }
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        UUID requestId = UUID.randomUUID();
        if (!codes.save(schoolEmail.address(), requestId, tokens.emailCodeHash(schoolEmail.address(), code),
                schoolEmail.universityName().orElse(requested))) {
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
    }

    public Verified verifyCode(String email, String code) {
        SchoolEmail schoolEmail = resolve(email);
        String school = codes.verifyAndConsume(schoolEmail.address(), tokens.emailCodeHash(schoolEmail.address(), code));
        var university = schoolEmail.universityName().or(() -> Optional.of(school).filter(s -> !s.isBlank()));
        return new Verified(tokens.issue(schoolEmail.address(), schoolEmail.domain(), university),
                university.orElse(schoolEmail.domain()), !users.existsByEmail(schoolEmail.address()));
    }

    public record Verified(String signupToken, String school, boolean profileRequired) {
    }

    private SchoolEmail resolve(String email) {
        EmailAddress address = EmailAddress.from(email);
        String domain = address.domain();
        Optional<String> university = universityDomains.findById(domain)
                .map(UniversityEmailDomain::getUniversityName);
        if (!domain.endsWith(".ac.kr") && university.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_EMAIL_DOMAIN);
        }
        return new SchoolEmail(address.value(), domain, university);
    }

    private record SchoolEmail(String address, String domain, Optional<String> universityName) {
    }
}
