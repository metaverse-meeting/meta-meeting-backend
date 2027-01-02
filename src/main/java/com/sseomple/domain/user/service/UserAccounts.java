package com.sseomple.domain.user.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.sseomple.domain.ticket.service.TicketService;
import com.sseomple.domain.user.EmailAddress;
import com.sseomple.domain.user.dto.UserRequests.Login;
import com.sseomple.domain.user.dto.UserRequests.ProfileUpdate;
import com.sseomple.domain.user.dto.UserRequests.Signup;
import com.sseomple.domain.user.dto.UserResponses.MyInfo;
import com.sseomple.domain.user.dto.UserResponses.Profile;
import com.sseomple.domain.user.dto.UserResponses.SignupResult;
import com.sseomple.domain.user.entity.User;
import com.sseomple.domain.user.repository.UsedSignupTokenRepository;
import com.sseomple.domain.user.repository.UserRepository;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

@Service
public class UserAccounts {

    private static final ZoneId KOREA = ZoneId.of("Asia/Seoul");
    private static final int BCRYPT_PASSWORD_MAX_BYTES = 72;

    private final UserRepository users;
    private final UsedSignupTokenRepository usedSignupTokens;
    private final SignupTokenIssuer signupTokens;
    private final PasswordEncoder passwords;
    private final UserSessions sessions;
    private final TicketService tickets;
    private final String dummyPasswordHash;

    public UserAccounts(UserRepository users, UsedSignupTokenRepository usedSignupTokens, SignupTokenIssuer signupTokens,
            PasswordEncoder passwords, UserSessions sessions, TicketService tickets) {
        this.users = users;
        this.usedSignupTokens = usedSignupTokens;
        this.signupTokens = signupTokens;
        this.passwords = passwords;
        this.sessions = sessions;
        this.tickets = tickets;
        this.dummyPasswordHash = passwords.encode("unused-for-sign-in");
    }

    @Transactional
    public SignupResult signup(Signup request) {
        SignupTokenIssuer.VerifiedEmail email = signupTokens.verify(request.signupToken());
        if (age(request.birthDate()) < 19) {
            throw new BusinessException(ErrorCode.UNDERAGE);
        }
        if (!fitsPasswordHash(request.password())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        if (!usedSignupTokens.consume(email.tokenId())) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        if (users.existsByEmail(email.email())) {
            throw new BusinessException(ErrorCode.EMAIL_DUPLICATED);
        }
        if (users.existsByNickname(request.nickname())) {
            throw new BusinessException(ErrorCode.NICKNAME_DUPLICATED);
        }

        User user = new User(email.email(), passwords.encode(request.password()), email.schoolDomain(),
                email.university(), request.gender(), request.birthDate(), request.nickname(), request.major(),
                request.mbti(), emptyToNull(request.introduction()), request.avatarCode());
        return new SignupResult(save(user).getId());
    }

    public UserSessions.TokenPair login(Login request) {
        if (!fitsPasswordHash(request.password())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        Optional<User> user = users.findByEmail(EmailAddress.from(request.email()).value());
        String storedHash = user.map(User::getPasswordHash).orElse(dummyPasswordHash);
        boolean matches = passwords.matches(request.password(), storedHash);
        if (!matches || user.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }
        return sessions.open(user.get().getId());
    }

    @Transactional(readOnly = true)
    public boolean nicknameAvailable(String nickname) {
        return !users.existsByNickname(nickname);
    }

    @Transactional(readOnly = true)
    public MyInfo myInfo(Long userId) {
        return response(findUser(userId));
    }

    /** 여러 회원의 프로필을 한 번에 조회한다. 없는 회원은 결과에서 빠진다. */
    @Transactional(readOnly = true)
    public Map<Long, Profile> profiles(Collection<Long> userIds) {
        return users.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, UserAccounts::profile));
    }

    @Transactional
    public MyInfo updateProfile(Long userId, ProfileUpdate request) {
        User user = findUser(userId);
        if (request.nickname() != null && !user.getNickname().equals(request.nickname())
                && users.existsByNicknameAndIdNot(request.nickname(), userId)) {
            throw new BusinessException(ErrorCode.NICKNAME_DUPLICATED);
        }

        user.updateProfile(
                valueOrCurrent(request.nickname(), user.getNickname()),
                valueOrCurrent(request.major(), user.getMajor()),
                request.mbti() == null ? user.getMbti() : emptyToNull(request.mbti()),
                request.introduction() == null ? user.getIntroduction() : emptyToNull(request.introduction()),
                valueOrCurrent(request.avatarCode(), user.getAvatarCode()));
        return response(save(user));
    }

    @Transactional
    public void withdraw(Long userId) {
        users.deleteById(userId);
    }

    private User findUser(Long userId) {
        return users.findById(userId).orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));
    }

    private User save(User user) {
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException conflict && conflict.getConstraintName() != null) {
                if (conflict.getConstraintName().endsWith("uk_users_email")) {
                    throw new BusinessException(ErrorCode.EMAIL_DUPLICATED);
                }
                if (conflict.getConstraintName().endsWith("uk_users_nickname")) {
                    throw new BusinessException(ErrorCode.NICKNAME_DUPLICATED);
                }
            }
            throw e;
        }
    }

    private MyInfo response(User user) {
        return new MyInfo(user.getId(), true, profile(user), tickets.remainingTickets(user.getId()));
    }

    private static Profile profile(User user) {
        return new Profile(user.getNickname(), user.getAvatarCode(), user.getUniversity(), user.getMajor(),
                age(user.getBirthDate()), user.getMbti(), user.getIntroduction());
    }

    private static int age(LocalDate birthDate) {
        return Period.between(birthDate, LocalDate.now(KOREA)).getYears();
    }

    private static boolean fitsPasswordHash(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length <= BCRYPT_PASSWORD_MAX_BYTES;
    }

    private static String valueOrCurrent(String requested, String current) {
        return requested == null ? current : requested;
    }

    private static String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
