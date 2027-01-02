package com.sseomple.global.websocket;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.stereotype.Component;

import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;
import com.sseomple.global.security.UserPrincipal;
import com.sseomple.global.websocket.ConversationMembership.Kind;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ConversationGuard implements ChannelInterceptor {

    private static final Pattern TOPIC = Pattern.compile("/topic/(group|pair)-sessions/([1-9][0-9]*)");

    private final List<ConversationMembership> memberships;
    private final AuthenticatedSockets sockets;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        var headers = message.getHeaders();
        String destination = SimpMessageHeaderAccessor.getDestination(headers);
        if (destination == null || !(destination.startsWith("/topic/group-sessions")
                || destination.startsWith("/topic/pair-sessions"))) {
            return message;
        }
        SimpMessageType type = SimpMessageHeaderAccessor.getMessageType(headers);
        if (type == SimpMessageType.SUBSCRIBE) {
            if (!(SimpMessageHeaderAccessor.getUser(headers) instanceof UserPrincipal user)
                    || !allowed(destination, user)) {
                throw new BusinessException(ErrorCode.NOT_SESSION_MEMBER);
            }
        } else if (type == SimpMessageType.MESSAGE) {
            // 발신자가 아니라 브로커가 선택한 수신자를 검사해 퇴장 후의 기존 구독도 차단한다.
            var receiver = sockets.user(SimpMessageHeaderAccessor.getSessionId(headers));
            if (receiver == null || !allowed(destination, receiver)) {
                return null;
            }
        }
        return message;
    }

    private boolean allowed(String destination, UserPrincipal user) {
        var topic = TOPIC.matcher(destination);
        if (!topic.matches()) {
            return false;
        }
        Kind kind = "group".equals(topic.group(1)) ? Kind.GROUP : Kind.PAIR;
        long id;
        try {
            id = Long.parseLong(topic.group(2));
        } catch (NumberFormatException e) {
            return false;
        }
        return memberships.stream().anyMatch(members -> members.includes(kind, id, user.userId()));
    }
}
