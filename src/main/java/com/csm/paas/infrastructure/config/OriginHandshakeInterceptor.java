package com.csm.paas.infrastructure.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.List;
import java.util.Map;

public class OriginHandshakeInterceptor implements HandshakeInterceptor {

    private static final Logger log = LoggerFactory.getLogger(OriginHandshakeInterceptor.class);

    private static final List<String> ALLOWED_ORIGINS = List.of(
            "http://localhost",
            "http://127.0.0.1"
    );

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String origin = request.getHeaders().getOrigin();
        if (origin == null || origin.isBlank()) {
            log.warn("WebSocket 握手拒绝：缺少 Origin 头");
            return false;
        }

        boolean allowed = ALLOWED_ORIGINS.stream().anyMatch(origin::startsWith);
        if (!allowed) {
            log.warn("WebSocket 握手拒绝：Origin 不在允许列表中, origin={}", origin);
            return false;
        }

        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
    }
}
