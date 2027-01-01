package com.sseomple.global.websocket;

import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.sseomple.domain.user.service.UserSessions;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class StompAuthChannelInterceptor implements ChannelInterceptor {

    private final UserSessions sessions;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor headers = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (headers != null && (headers.getCommand() == StompCommand.CONNECT
                || headers.getCommand() == StompCommand.STOMP)) {
            headers.setUser(sessions.authenticateBearer(headers.getFirstNativeHeader(HttpHeaders.AUTHORIZATION))
                    .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN)));
        }
        // TODO: 그룹·1:1 대화 경로는 SUBSCRIBE할 때 참가자인지 확인한다.
        // TODO: /topic, /queue로 직접 SEND하는 메시지를 막는다. 클라이언트는 /app으로만 보낸다.
        return message;
    }
}
