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
    private final AuthenticatedSockets sockets;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor headers = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (headers != null && (headers.getCommand() == StompCommand.CONNECT
                || headers.getCommand() == StompCommand.STOMP)) {
            var user = sessions.authenticateBearer(headers.getFirstNativeHeader(HttpHeaders.AUTHORIZATION))
                    .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));
            sockets.bind(headers.getSessionId(), user);
            // 인증 조회와 연결 등록 사이에 로그아웃·탈퇴가 커밋되었을 수도 있다.
            if (!sessions.isActive(user)) {
                throw new BusinessException(ErrorCode.INVALID_TOKEN);
            }
            headers.setUser(user);
        }
        if (headers != null) {
            validateDestination(headers);
        }
        return message;
    }

    private static void validateDestination(StompHeaderAccessor headers) {
        String destination = headers.getDestination();
        if (headers.getCommand() == StompCommand.SEND && (destination == null || !destination.startsWith("/app/"))) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        // /queue의 실제 구독 주소는 사용자별 목적지를 해석할 때 서버가 만든다.
        if (headers.getCommand() == StompCommand.SUBSCRIBE && !canSubscribe(destination)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    private static boolean canSubscribe(String destination) {
        return destination != null && (destination.startsWith("/user/queue/") || destination.startsWith("/topic/"))
                && destination.chars().noneMatch(ch -> ch == '*' || ch == '?' || ch == '{' || ch == '}');
    }
}
