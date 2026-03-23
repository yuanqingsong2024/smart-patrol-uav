package com.smartpatrol.shared.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class TaskWebSocketConfig implements WebSocketConfigurer {
    private final TaskWebSocketBroadcaster broadcaster;
    private final ObjectMapper objectMapper;
    private final WebSocketGatewayProperties properties;

    public TaskWebSocketConfig(
        TaskWebSocketBroadcaster broadcaster,
        ObjectMapper objectMapper,
        WebSocketGatewayProperties properties
    ) {
        this.broadcaster = broadcaster;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(new TaskWebSocketHandler(broadcaster, objectMapper, properties), "/ws/tasks")
            .setAllowedOriginPatterns("*")
            .addInterceptors(new WebSocketAuthInterceptor(properties));
    }
}
