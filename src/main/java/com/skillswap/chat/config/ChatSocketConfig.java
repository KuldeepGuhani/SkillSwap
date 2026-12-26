package com.skillswap.chat.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
public class ChatSocketConfig implements WebSocketMessageBrokerConfigurer {
    private final JwtDecoder decoder;

    public ChatSocketConfig(JwtDecoder decoder) { this.decoder = decoder; }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/api/chat-socket");
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ChannelInterceptor() {
            @Override
            public Message<?> preSend(Message<?> message, MessageChannel channel) {
                var frame = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
                if (frame == null || frame.getCommand() == null) return message;
                switch (frame.getCommand()) {
                    case CONNECT, STOMP -> {
                        String auth = frame.getFirstNativeHeader("Authorization");
                        if (auth == null || !auth.startsWith("Bearer ")) throw denied();
                        var jwt = decoder.decode(auth.substring(7));
                        frame.setUser(new JwtAuthenticationToken(jwt, java.util.List.of(), jwt.getSubject()));
                    }
                    case SUBSCRIBE -> {
                        if (frame.getUser() == null || !"/user/queue/chat".equals(frame.getDestination())) {
                            throw denied();
                        }
                    }
                    case DISCONNECT, UNSUBSCRIBE -> { }
                    default -> throw denied();
                }
                return message;
            }

            private AccessDeniedException denied() { return new AccessDeniedException("Invalid chat operation"); }
        });
    }
}
