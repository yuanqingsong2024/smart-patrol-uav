package com.smartpatrol.shared.realtime;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

@Component
public class TaskWebSocketBroadcaster {
    private static final Logger log = LoggerFactory.getLogger(TaskWebSocketBroadcaster.class);

    private final ConcurrentHashMap<String, SessionState> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final WebSocketGatewayProperties properties;
    private final AtomicLong sequence = new AtomicLong(0);
    private final Deque<GatewayEvent> backlog = new ArrayDeque<>();
    private final ConcurrentHashMap<String, Instant> alertLastSent = new ConcurrentHashMap<>();

    public TaskWebSocketBroadcaster(ObjectMapper objectMapper, WebSocketGatewayProperties properties) {
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    public void register(WebSocketSession session) {
        String userId = resolveAttribute(session, "userId", "anonymous");
        String projectId = resolveAttribute(session, "projectId", null);
        sessions.put(session.getId(), new SessionState(session, userId, projectId));
    }

    public void register(WebSocketSession session, String userId, String projectId) {
        sessions.put(session.getId(), new SessionState(session, userId, projectId));
    }

    public void unregister(WebSocketSession session) {
        sessions.remove(session.getId());
    }

    public void broadcast(String type, Object payload) {
        broadcast(type, payload, null);
    }

    public void broadcast(String type, Object payload, String projectId) {
        GatewayEvent event = recordEvent(type, payload, projectId);
        sessions.values().forEach(state -> pushToSession(state, event));
    }

    public void subscribe(WebSocketSession session, Set<String> topics, Long lastEventId) {
        SessionState state = sessions.get(session.getId());
        if (state == null) {
            return;
        }
        state.updateTopics(topics, properties.getMaxSubscriptions());
        if (lastEventId != null) {
            replay(state, lastEventId);
        }
    }

    public void unsubscribe(WebSocketSession session, Set<String> topics) {
        SessionState state = sessions.get(session.getId());
        if (state == null) {
            return;
        }
        state.removeTopics(topics);
    }

    public void replay(WebSocketSession session, long lastEventId) {
        SessionState state = sessions.get(session.getId());
        if (state == null) {
            return;
        }
        replay(state, lastEventId);
    }

    public void sendToSession(WebSocketSession session, String type, Object payload) {
        SessionState state = sessions.get(session.getId());
        if (state == null) {
            return;
        }
        GatewayEvent event = new GatewayEvent(sequence.incrementAndGet(), type, payload, state.projectId, Instant.now());
        pushToSession(state, event);
    }

    private void replay(SessionState state, long lastEventId) {
        List<GatewayEvent> snapshot;
        synchronized (backlog) {
            snapshot = new ArrayList<>(backlog);
        }
        snapshot.stream()
            .filter(event -> event.sequence > lastEventId)
            .filter(event -> state.accepts(event))
            .forEach(event -> pushToSession(state, event));
    }

    private GatewayEvent recordEvent(String type, Object payload, String projectId) {
        GatewayEvent event = new GatewayEvent(
            sequence.incrementAndGet(),
            type,
            payload,
            projectId,
            Instant.now()
        );
        synchronized (backlog) {
            backlog.addLast(event);
            int limit = Math.max(1, properties.getBacklogSize());
            while (backlog.size() > limit) {
                backlog.pollFirst();
            }
        }
        return event;
    }

    private void pushToSession(SessionState state, GatewayEvent event) {
        WebSocketSession session = state.session;
        if (!session.isOpen()) {
            return;
        }
        if (shouldSuppressAlert(event)) {
            return;
        }
        if (!state.accepts(event)) {
            return;
        }
        if (!state.tryAcquire(properties.getMaxMessagesPerSecond(), Instant.now())) {
            log.debug("WebSocket drop due to rate limit. session={}, type={}", session.getId(), event.type);
            return;
        }
        Map<String, Object> message = Map.of(
            "eventId", String.valueOf(event.sequence),
            "type", event.type,
            "timestamp", event.timestamp.toString(),
            "data", event.payload
        );
        try {
            String json = objectMapper.writeValueAsString(message);
            session.sendMessage(new TextMessage(json));
        } catch (IOException ex) {
            log.debug("WebSocket send failed. session={}, error={}", session.getId(), ex.getMessage());
        }
    }

    private boolean shouldSuppressAlert(GatewayEvent event) {
        if (event == null || event.type == null) {
            return false;
        }
        if (!event.type.startsWith("alert")) {
            return false;
        }
        int suppression = properties.getAlertSuppressionSeconds();
        if (suppression <= 0) {
            return false;
        }
        String key = resolveAlertKey(event.payload);
        if (key == null) {
            return false;
        }
        Instant now = Instant.now();
        Instant last = alertLastSent.get(key);
        if (last != null && now.isBefore(last.plusSeconds(suppression))) {
            return true;
        }
        alertLastSent.put(key, now);
        return false;
    }

    private String resolveAlertKey(Object payload) {
        if (payload instanceof Map<?, ?> map) {
            Object id = map.get("id");
            Object code = map.get("code");
            Object message = map.get("message");
            Object level = map.get("level");
            if (id != null) {
                return "id:" + id;
            }
            if (code != null) {
                return "code:" + code;
            }
            if (message != null) {
                return "message:" + message + "|level:" + (level == null ? "info" : level);
            }
        }
        return null;
    }

    private String resolveAttribute(WebSocketSession session, String key, String fallback) {
        Object value = session.getAttributes().get(key);
        return value == null ? fallback : String.valueOf(value);
    }

    private static final class GatewayEvent {
        private final long sequence;
        private final String type;
        private final Object payload;
        private final String projectId;
        private final Instant timestamp;

        private GatewayEvent(long sequence, String type, Object payload, String projectId, Instant timestamp) {
            this.sequence = sequence;
            this.type = type;
            this.payload = payload;
            this.projectId = projectId;
            this.timestamp = timestamp;
        }
    }

    private static final class SessionState {
        private final WebSocketSession session;
        private final String userId;
        private final String projectId;
        private Set<String> topics = Set.of();
        private long windowSecond = 0;
        private int windowCount = 0;

        private SessionState(WebSocketSession session, String userId, String projectId) {
            this.session = session;
            this.userId = userId;
            this.projectId = projectId;
        }

        private void updateTopics(Set<String> newTopics, int max) {
            if (newTopics == null || newTopics.isEmpty()) {
                topics = Set.of();
                return;
            }
            topics = newTopics.stream()
                .filter(topic -> topic != null && !topic.isBlank())
                .limit(Math.max(1, max))
                .map(String::trim)
                .collect(Collectors.toSet());
        }

        private void removeTopics(Set<String> removed) {
            if (removed == null || removed.isEmpty() || topics.isEmpty()) {
                return;
            }
            Set<String> next = topics.stream()
                .filter(topic -> !removed.contains(topic))
                .collect(Collectors.toSet());
            topics = next;
        }

        private boolean accepts(GatewayEvent event) {
            if (event == null) {
                return false;
            }
            if (projectId != null && event.projectId != null && !projectId.equals(event.projectId)) {
                return false;
            }
            if (topics == null || topics.isEmpty()) {
                return true;
            }
            for (String topic : topics) {
                if (topic.endsWith(".*")) {
                    String prefix = topic.substring(0, topic.length() - 2);
                    if (event.type.startsWith(prefix)) {
                        return true;
                    }
                } else if (topic.equalsIgnoreCase(event.type)) {
                    return true;
                }
            }
            return false;
        }

        private boolean tryAcquire(int maxPerSecond, Instant now) {
            if (maxPerSecond <= 0) {
                return true;
            }
            long second = now == null ? 0 : now.getEpochSecond();
            if (second != windowSecond) {
                windowSecond = second;
                windowCount = 0;
            }
            if (windowCount >= maxPerSecond) {
                return false;
            }
            windowCount++;
            return true;
        }
    }
}
