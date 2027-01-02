package com.sseomple.global.websocket;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

import com.sseomple.global.config.CorsProperties;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    /** 서버가 보내는 간격과 클라이언트에게 기대하는 간격(ms). 끊긴 연결을 감지하는 데 쓴다. */
    private static final long[] HEARTBEAT = {10_000, 10_000};

    private final CorsProperties corsProperties;
    private final StompAuthChannelInterceptor authInterceptor;
    private final SpaceEntryGuard entryGuard;
    private final AuthenticatedSockets sockets;
    private final ConversationGuard conversationGuard;
    private final TaskScheduler taskScheduler;

    /** 스케줄러는 Spring이 이 설정을 읽어 만드는 빈이라 순환 참조를 피하려고 지연 주입한다. */
    public WebSocketConfig(CorsProperties corsProperties, StompAuthChannelInterceptor authInterceptor,
            SpaceEntryGuard entryGuard, AuthenticatedSockets sockets, ConversationGuard conversationGuard,
            @Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler taskScheduler) {
        this.corsProperties = corsProperties;
        this.authInterceptor = authInterceptor;
        this.entryGuard = entryGuard;
        this.sockets = sockets;
        this.conversationGuard = conversationGuard;
        this.taskScheduler = taskScheduler;
    }

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registry) {
        registry.addDecoratorFactory(sockets);
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOrigins(corsProperties.allowedOrigins().toArray(String[]::new));
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.setApplicationDestinationPrefixes("/app");
        registry.enableSimpleBroker("/topic", "/queue")
                .setHeartbeatValue(HEARTBEAT)
                .setTaskScheduler(taskScheduler);
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authInterceptor, conversationGuard, entryGuard);
    }

    @Override
    public void configureClientOutboundChannel(ChannelRegistration registration) {
        registration.interceptors(conversationGuard);
    }
}
