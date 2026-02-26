package com.mycompany.sentry.config;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * Channel Interceptor để set Principal từ WebSocket session attributes
 * Giúp Principal có sẵn trong các event listeners và message handlers
 */
@Component
public class WebSocketChannelInterceptor implements ChannelInterceptor {

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            // Lấy username từ session attributes (đã được set bởi WebSocketAuthInterceptor)
            Object username = accessor.getSessionAttributes().get("username");
            
            if (username != null) {
                // Tạo Principal từ username
                Principal principal = new Principal() {
                    @Override
                    public String getName() {
                        return username.toString();
                    }
                };
                accessor.setUser(principal);
            }
        }
        
        return message;
    }
}

