package com.asyncsim.wamp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class WampBroker {
    private static final Logger log = LoggerFactory.getLogger(WampBroker.class);

    private final ObjectMapper objectMapper;
    private final AtomicLong subscriptionIds = new AtomicLong(1000);
    private final AtomicLong publicationIds = new AtomicLong(5000);
    private final Map<String, Map<WebSocketSession, Long>> subscriptions = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> subscriptionKeysBySession = new ConcurrentHashMap<>();

    public WampBroker(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public long subscribe(WebSocketSession session, String realm, String topic) {
        long subscriptionId = subscriptionIds.incrementAndGet();
        String key = key(realm, topic);
        subscriptions.computeIfAbsent(key, ignored -> new ConcurrentHashMap<>()).put(session, subscriptionId);
        subscriptionKeysBySession.computeIfAbsent(session.getId(), ignored -> ConcurrentHashMap.newKeySet()).add(key);
        log.info("WAMP subscription created sessionId={} realm={} topic={} subscriptionId={}", session.getId(), realm, topic, subscriptionId);
        return subscriptionId;
    }

    public boolean publish(String realm, String topic, String payload) {
        String key = key(realm, topic);
        Map<WebSocketSession, Long> sessions = subscriptions.getOrDefault(key, Map.of());
        if (sessions.isEmpty()) {
            log.info("WAMP publish skipped, no subscribers realm={} topic={}", realm, topic);
            return true;
        }

        Object payloadObject = parsePayload(payload);
        long publicationId = publicationIds.incrementAndGet();
        boolean success = true;
        for (Map.Entry<WebSocketSession, Long> entry : sessions.entrySet()) {
            WebSocketSession session = entry.getKey();
            if (!session.isOpen()) {
                success = false;
                continue;
            }
            List<Object> event = List.of(8, entry.getValue(), publicationId, Map.of(), payloadObject);
            try {
                String frameText = objectMapper.writeValueAsString(event);
                synchronized (session) {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(frameText));
                    }
                }
            } catch (IOException ex) {
                log.warn("WAMP event send failed sessionId={} realm={} topic={} error={}", session.getId(), realm, topic, ex.getMessage());
                success = false;
            }
        }
        log.info("WAMP published realm={} topic={} subscribers={} publicationId={}", realm, topic, sessions.size(), publicationId);
        return success;
    }

    public void remove(WebSocketSession session) {
        Set<String> keys = subscriptionKeysBySession.remove(session.getId());
        if (keys == null) {
            return;
        }
        for (String key : keys) {
            Map<WebSocketSession, Long> sessions = subscriptions.get(key);
            if (sessions != null) {
                sessions.remove(session);
            }
        }
    }

    public long sessionId() {
        return ThreadLocalRandom.current().nextLong(1_000_000L, 9_999_999L);
    }

    private Object parsePayload(String payload) {
        try {
            return objectMapper.readValue(payload, Object.class);
        } catch (JsonProcessingException ex) {
            return payload;
        }
    }

    private String key(String realm, String topic) {
        return realm + "::" + topic;
    }
}
