package com.sseomple.global.websocket;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Predicate;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;
import org.springframework.web.socket.handler.WebSocketHandlerDecoratorFactory;

import com.sseomple.domain.user.service.UserAccounts.AccountWithdrawn;
import com.sseomple.domain.user.service.UserSessions.LoggedOut;
import com.sseomple.global.exception.BusinessException;
import com.sseomple.global.exception.ErrorCode;
import com.sseomple.global.security.UserPrincipal;

import lombok.extern.slf4j.Slf4j;

/** 단일 브로커 인스턴스의 연결을 추적한다. 하나의 로그인에서 여러 탭을 열 수 있다. */
@Component
@Slf4j
public class AuthenticatedSockets implements WebSocketHandlerDecoratorFactory {

    private final ConcurrentMap<String, Socket> sockets = new ConcurrentHashMap<>();

    @Override
    public WebSocketHandler decorate(WebSocketHandler handler) {
        return new WebSocketHandlerDecorator(handler) {
            @Override
            public void afterConnectionEstablished(WebSocketSession session) throws Exception {
                sockets.put(session.getId(), new Socket(session, null));
                try {
                    super.afterConnectionEstablished(session);
                } catch (Exception e) {
                    sockets.remove(session.getId());
                    throw e;
                }
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
                sockets.remove(session.getId());
                super.afterConnectionClosed(session, status);
            }
        };
    }

    UserPrincipal user(String socketId) {
        Socket socket = socketId == null ? null : sockets.get(socketId);
        return socket == null ? null : socket.user();
    }

    public void bind(String socketId, UserPrincipal user) {
        Socket bound = sockets.computeIfPresent(socketId, (id, socket) ->
                socket.user() == null ? new Socket(socket.session(), user) : socket);
        if (bound == null || !user.equals(bound.user())) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
    }

    @TransactionalEventListener
    public void loggedOut(LoggedOut event) {
        disconnect(event.principal()::equals);
    }

    @TransactionalEventListener
    public void withdrawn(AccountWithdrawn event) {
        disconnect(user -> event.userId().equals(user.userId()));
    }

    private void disconnect(Predicate<UserPrincipal> revoked) {
        sockets.forEach((id, socket) -> {
            if (socket.user() != null && revoked.test(socket.user())) {
                try {
                    socket.session().close(CloseStatus.POLICY_VIOLATION);
                } catch (IOException | IllegalStateException e) {
                    log.warn("WebSocket 종료 실패 {}", id, e);
                }
            }
        });
    }

    private record Socket(WebSocketSession session, UserPrincipal user) {
    }
}
