package com.sseomple.global.websocket;

import java.time.OffsetDateTime;
import java.time.ZoneId;

/** STOMP 공통 이벤트. sentAt이 없으면 프론트가 메시지를 버리므로 항상 of로 만든다. */
public record StompEvent<T>(String type, T data, OffsetDateTime sentAt) {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    public static <T> StompEvent<T> of(String type, T data) {
        return new StompEvent<>(type, data, OffsetDateTime.now(SEOUL));
    }
}
