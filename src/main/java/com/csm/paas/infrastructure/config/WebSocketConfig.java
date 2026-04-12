package com.csm.paas.infrastructure.config;

import com.csm.paas.interfaces.websocket.LogsWebSocketHandler;
import com.csm.paas.interfaces.websocket.TerminalWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final TerminalWebSocketHandler terminalWebSocketHandler;
    private final LogsWebSocketHandler logsWebSocketHandler;

    public WebSocketConfig(TerminalWebSocketHandler terminalWebSocketHandler, LogsWebSocketHandler logsWebSocketHandler) {
        this.terminalWebSocketHandler = terminalWebSocketHandler;
        this.logsWebSocketHandler = logsWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(terminalWebSocketHandler, "/api/v1/ws/pods/terminal/*/*").setAllowedOrigins("*");
        registry.addHandler(logsWebSocketHandler, "/api/v1/ws/pods/logs/*/*").setAllowedOrigins("*");
    }
}
