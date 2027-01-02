package com.sseomple.global.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.support.MessageBuilder;

import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;
import com.sseomple.global.security.UserPrincipal;
import com.sseomple.global.websocket.ConversationMembership.Kind;

class ConversationGuardTest {

    @ParameterizedTest
    @CsvSource({"GROUP, /topic/group-sessions/41", "PAIR, /topic/pair-sessions/41"})
    void 구독자와_실제_수신자를_각각_검사하고_퇴장하면_전송하지_않는다(Kind kind, String topic) {
        var sockets = mock(AuthenticatedSockets.class);
        var member = new UserPrincipal(5L, "login");
        var outsider = new UserPrincipal(6L, "other");
        var active = new AtomicBoolean(true);
        ConversationMembership membership = (type, id, user) ->
                type == kind && id == 41 && user == 5 && active.get();
        var guard = new ConversationGuard(List.of(membership), sockets);
        var headers = SimpMessageHeaderAccessor.create(SimpMessageType.SUBSCRIBE);
        headers.setDestination(topic);
        headers.setUser(outsider);
        var rejected = MessageBuilder.createMessage(new byte[0], headers.getMessageHeaders());
        assertThatThrownBy(() -> guard.preSend(rejected, null)).isInstanceOfSatisfying(BusinessException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.NOT_SESSION_MEMBER));

        var request = SimpMessageHeaderAccessor.create(SimpMessageType.SUBSCRIBE);
        request.setDestination(topic);
        request.setUser(member);
        var subscribe = MessageBuilder.createMessage(new byte[0], request.getMessageHeaders());
        assertThat(guard.preSend(subscribe, null)).isSameAs(subscribe);

        var delivery = SimpMessageHeaderAccessor.create(SimpMessageType.MESSAGE);
        delivery.setDestination(topic);
        delivery.setSessionId("tab");
        delivery.setUser(member);
        var message = MessageBuilder.createMessage(new byte[0], delivery.getMessageHeaders());
        when(sockets.user("tab")).thenReturn(outsider, member);
        assertThat(guard.preSend(message, null)).isNull();
        assertThat(guard.preSend(message, null)).isSameAs(message);
        active.set(false);
        assertThat(guard.preSend(message, null)).isNull();
    }
}
