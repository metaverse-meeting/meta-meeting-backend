package com.sseomple.global.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 오류 코드. docs/API-SPEC.md 3.7과 함께 수정한다. */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "입력값을 확인해 주세요."),
    FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없어요."),
    NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 정보를 찾을 수 없어요."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식이에요."),
    INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "일시적인 오류가 발생했어요. 잠시 후 다시 시도해 주세요."),

    // 회원·이벤트
    INVALID_EMAIL_DOMAIN(HttpStatus.BAD_REQUEST, "가입할 수 있는 학교 이메일이 아니에요."),
    INVALID_VERIFICATION_CODE(HttpStatus.BAD_REQUEST, "인증번호가 맞지 않아요."),
    EMAIL_CODE_EXPIRED(HttpStatus.BAD_REQUEST, "인증번호가 만료되었어요. 새 번호를 받아 주세요."),
    EMAIL_CODE_EXHAUSTED(HttpStatus.BAD_REQUEST, "인증번호를 5번 틀렸어요. 새 번호를 받아 주세요."),
    EMAIL_CODE_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "잠시 후에 인증번호를 다시 요청해 주세요."),
    EMAIL_DELIVERY_FAILED(HttpStatus.SERVICE_UNAVAILABLE, "인증 메일을 보낼 수 없어요. 잠시 후 다시 시도해 주세요."),
    INVALID_TOKEN(HttpStatus.UNAUTHORIZED, "로그인이 필요해요."),
    EVENT_NOT_OPEN(HttpStatus.FORBIDDEN, "지금은 이벤트 시간이 아니에요."),
    INVALID_INVITE_CODE(HttpStatus.BAD_REQUEST, "사용할 수 없는 초대 코드예요."),
    ENTRY_CLOSED(HttpStatus.FORBIDDEN, "새 만남이 마감되었어요."),
    MICROPHONE_REQUIRED(HttpStatus.FORBIDDEN, "그룹 대화 전에 마이크를 확인해 주세요."),
    NOT_INVITED(HttpStatus.FORBIDDEN, "초대 코드를 먼저 등록해 주세요."),
    UNDERAGE(HttpStatus.FORBIDDEN, "만 19세 이상만 가입할 수 있어요."),
    NICKNAME_DUPLICATED(HttpStatus.CONFLICT, "이미 사용 중인 닉네임이에요."),
    EMAIL_DUPLICATED(HttpStatus.CONFLICT, "이미 가입한 이메일이에요."),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호를 확인해 주세요."),

    // 그룹·1:1 대화
    NOT_SESSION_MEMBER(HttpStatus.FORBIDDEN, "이 대화의 참가자가 아니에요."),
    NO_TICKET(HttpStatus.CONFLICT, "남은 신청권이 없어요."),
    CAMPUS_SIDE_FULL(HttpStatus.CONFLICT, "내 자리가 마감되었어요."),
    CAMPUS_NOT_AVAILABLE(HttpStatus.CONFLICT, "지금은 입장할 수 없는 캠퍼스예요."),
    ALREADY_IN_SESSION(HttpStatus.CONFLICT, "이미 대기 중이거나 대화 중이에요."),
    STAGE_CLOSED(HttpStatus.CONFLICT, "제출 시간이 지났어요."),

    // 귓속말
    WHISPER_TOO_FAR(HttpStatus.CONFLICT, "상대가 가까이 있지 않아요."),
    WHISPER_BUSY(HttpStatus.CONFLICT, "상대가 다른 귓속말 중이에요.");

    private final HttpStatus status;
    private final String message;
}
