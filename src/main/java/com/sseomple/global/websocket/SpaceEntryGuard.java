package com.sseomple.global.websocket;

import java.util.regex.Pattern;

import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import com.sseomple.domain.event.service.EventAdmissions;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;
import com.sseomple.global.response.ApiResponse.ErrorResponse;
import com.sseomple.global.security.UserPrincipal;

@Component
public class SpaceEntryGuard implements ChannelInterceptor {

    private static final Pattern SPACE_ENTRY = Pattern.compile("/app/spaces/([^/]+)/enter");

    private final EventAdmissions admissions;
    private final SimpMessagingTemplate messaging;

    public SpaceEntryGuard(EventAdmissions admissions, @Lazy SimpMessagingTemplate messaging) {
        this.admissions = admissions;
        this.messaging = messaging;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor headers = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (headers == null || headers.getCommand() != StompCommand.SEND || headers.getDestination() == null) {
            return message;
        }
        var destination = SPACE_ENTRY.matcher(headers.getDestination());
        if (!destination.matches()) {
            return message;
        }
        if (!(headers.getUser() instanceof UserPrincipal user)) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        try {
            Long eventId = admissions.requireSpaceEntry(user.userId(), destination.group(1));
            return MessageBuilder.fromMessage(message).setHeader("eventId", eventId).build();
        } catch (BusinessException e) {
            var reply = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
            reply.setSessionId(headers.getSessionId());
            reply.setLeaveMutable(true);
            var error = new ErrorResponse(e.getErrorCode().name(), e.getMessage());
            messaging.convertAndSendToUser(user.getName(), "/queue/errors", StompEvent.of("ERROR", error),
                    reply.getMessageHeaders());
            return null;
        }
    }
}
