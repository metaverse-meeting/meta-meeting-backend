package com.sseomple.domain.connection.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.sseomple.global.websocket.StompEvent;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
class ConnectionNotifications {

    private final SimpMessagingTemplate messaging;

    @TransactionalEventListener
    public void send(ConnectionResult result) {
        messaging.convertAndSendToUser(Long.toString(result.recipientId()), "/queue/notifications",
                StompEvent.of("CONNECTION_RESULT", result.data()));
    }
}
