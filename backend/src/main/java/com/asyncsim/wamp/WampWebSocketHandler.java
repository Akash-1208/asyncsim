package com.asyncsim.wamp;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.List;
import java.util.Map;

@Component
public class WampWebSocketHandler extends TextWebSocketHandler {
    private static final Logger log = LoggerFactory.getLogger(WampWebSocketHandler.class);

    private final ObjectMapper objectMapper;
    private final WampBroker broker;

    public WampWebSocketHandler(ObjectMapper objectMapper, WampBroker broker) {
        this.objectMapper = objectMapper;
        this.broker = broker;
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        List<Object> frame = objectMapper.readValue(message.getPayload(), new TypeReference<>() {
        });
        int type = ((Number) frame.get(0)).intValue();
        switch (type) {
            case 1 -> handleHello(session, frame);
            case 32 -> handleSubscribe(session, frame);
            case 6 -> session.close(CloseStatus.NORMAL);
            default -> log.info("Ignoring unsupported WAMP frame type={} sessionId={}", type, session.getId());
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        broker.remove(session);
    }

    private void handleHello(WebSocketSession session, List<Object> frame) throws Exception {
        String realm = String.valueOf(frame.get(1));
        session.getAttributes().put("wampRealm", realm);
        List<Object> welcome = List.of(
                2,
                broker.sessionId(),
                Map.of("roles", Map.of("broker", Map.of("features", Map.of())))
        );
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(welcome)));
        log.info("WAMP session welcomed sessionId={} realm={}", session.getId(), realm);
    }

    private void handleSubscribe(WebSocketSession session, List<Object> frame) throws Exception {
        long requestId = ((Number) frame.get(1)).longValue();
        String topic = String.valueOf(frame.get(3));
        String realm = String.valueOf(session.getAttributes().getOrDefault("wampRealm", "default"));
        long subscriptionId = broker.subscribe(session, realm, topic);
        session.sendMessage(new TextMessage(objectMapper.writeValueAsString(List.of(33, requestId, subscriptionId))));
    }
}
