package com.smartpatrol.shared.realtime;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

public class TaskWebSocketHandler extends TextWebSocketHandler {
    private final TaskWebSocketBroadcaster broadcaster;
    private final ObjectMapper objectMapper;
    private final WebSocketGatewayProperties properties;

    public TaskWebSocketHandler(
        TaskWebSocketBroadcaster broadcaster,
        ObjectMapper objectMapper,
        WebSocketGatewayProperties properties
    ) {
        this.broadcaster = broadcaster;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        broadcaster.register(session);
        Long lastEventId = resolveLongParam(session, "lastEventId");
        if (lastEventId != null) {
            broadcaster.replay(session, lastEventId);
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        broadcaster.unregister(session);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Map<String, Object> payload;
        try {
            payload = objectMapper.readValue(message.getPayload(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            return;
        }
        String action = payload.get("action") == null ? null : String.valueOf(payload.get("action"));
        if (action == null || action.isBlank()) {
            return;
        }
        switch (action) {
            case "subscribe" -> {
                Set<String> topics = resolveTopics(payload.get("topics"));
                Long lastEventId = resolveLong(payload.get("lastEventId"));
                broadcaster.subscribe(session, topics, lastEventId);
            }
            case "unsubscribe" -> {
                Set<String> topics = resolveTopics(payload.get("topics"));
                broadcaster.unsubscribe(session, topics);
            }
            case "resume" -> {
                Long lastEventId = resolveLong(payload.get("lastEventId"));
                if (lastEventId != null) {
                    broadcaster.replay(session, lastEventId);
                }
            }
            case "ping" -> broadcaster.sendToSession(session, "gateway.pong", Map.of("ts", System.currentTimeMillis()));
            default -> {
                // ignore unsupported action
            }
        }
    }

    private Set<String> resolveTopics(Object raw) {
        if (raw instanceof List<?> list) {
            return list.stream()
                .map(String::valueOf)
                .filter(item -> item != null && !item.isBlank())
                .limit(Math.max(1, properties.getMaxSubscriptions()))
                .collect(Collectors.toSet());
        }
        if (raw instanceof String text && !text.isBlank()) {
            return Set.of(text.trim());
        }
        return Set.of();
    }

    private Long resolveLong(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Long resolveLongParam(WebSocketSession session, String key) {
        if (session.getUri() == null || session.getUri().getQuery() == null) {
            return null;
        }
        String[] parts = session.getUri().getQuery().split("&");
        for (String part : parts) {
            String[] pair = part.split("=", 2);
            if (pair.length == 2 && pair[0].equals(key)) {
                return resolveLong(pair[1]);
            }
        }
        return null;
    }
}
