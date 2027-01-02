package com.sseomple.global.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;

import com.sseomple.domain.user.service.UserSessions;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;

class StompDestinationTest {

    private final StompAuthChannelInterceptor interceptor =
            new StompAuthChannelInterceptor(mock(UserSessions.class), new AuthenticatedSockets());

    @ParameterizedTest
    @CsvSource({"SUBSCRIBE, /queue/notifications", "SUBSCRIBE, /topic/*", "SEND, /topic/notifications"})
    void 브로커_내부_큐와_패턴_구독과_직접_발행을_거절한다(StompCommand command, String destination) {
        var headers = StompHeaderAccessor.create(command);
        headers.setDestination(destination);
        var message = MessageBuilder.createMessage(new byte[0], headers.getMessageHeaders());

        assertThatThrownBy(() -> interceptor.preSend(message, null))
                .isInstanceOfSatisfying(BusinessException.class, error ->
                        assertThat(error.getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN));
    }
}
