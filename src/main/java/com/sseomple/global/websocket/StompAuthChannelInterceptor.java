package com.sseomple.global.websocket;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

/** STOMP 인증 확장 지점. 지금은 인증하지 않고 메시지를 그대로 넘긴다. */
@Component
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        // TODO: CONNECT의 Authorization 헤더를 검증하고 사용자(Principal)를 등록한다.
        // TODO: 그룹·1:1 대화 경로는 SUBSCRIBE할 때 참가자인지 확인한다.
        // TODO: /topic, /queue로 직접 SEND하는 메시지를 막는다. 클라이언트는 /app으로만 보낸다.
        return message;
    }
}
