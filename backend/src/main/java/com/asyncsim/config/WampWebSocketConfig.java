package com.asyncsim.config;

import com.asyncsim.wamp.WampWebSocketHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;
import org.springframework.web.socket.server.support.WebSocketHttpRequestHandler;
import org.springframework.web.servlet.handler.SimpleUrlHandlerMapping;

import java.util.Map;

/**
 * Registers the raw WAMP WebSocket endpoint at /api/fleet/wamp/ as a direct
 * SimpleUrlHandlerMapping bean with order=0 (highest priority).
 *
 * This approach bypasses the @EnableWebSocket / @EnableWebSocketMessageBroker conflict
 * entirely - no WebSocketConfigurer, no competing infrastructure. The WAMP handler is
 * registered directly into Spring MVC's handler mapping chain at the highest priority.
 */
@Configuration
public class WampWebSocketConfig {

    private final WampWebSocketHandler handler;

    public WampWebSocketConfig(WampWebSocketHandler handler) {
        this.handler = handler;
    }

    @Bean
    public SimpleUrlHandlerMapping wampHandlerMapping() {
        DefaultHandshakeHandler handshakeHandler = new DefaultHandshakeHandler();
        handshakeHandler.setSupportedProtocols("wamp.2.json");

        WebSocketHttpRequestHandler requestHandler =
                new WebSocketHttpRequestHandler(handler, handshakeHandler);

        SimpleUrlHandlerMapping mapping = new SimpleUrlHandlerMapping();
        mapping.setOrder(0); // highest priority - evaluated before VendorTriggerController
        mapping.setUrlMap(Map.of(
                "/api/fleet/wamp", requestHandler,
                "/api/fleet/wamp/", requestHandler
        ));
        return mapping;
    }
}
