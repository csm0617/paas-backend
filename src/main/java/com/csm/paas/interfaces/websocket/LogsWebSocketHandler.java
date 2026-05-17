package com.csm.paas.interfaces.websocket;

import com.csm.paas.infrastructure.k8s.service.K8sExecService;
import io.fabric8.kubernetes.client.dsl.LogWatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class LogsWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(LogsWebSocketHandler.class);

    private final K8sExecService k8sExecService;
    private final Map<String, LogWatch> logWatches = new ConcurrentHashMap<>();

    public LogsWebSocketHandler(K8sExecService k8sExecService) {
        this.k8sExecService = k8sExecService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        URI uri = session.getUri();
        String path = uri != null ? uri.getPath() : null;
        if (path == null) {
            session.close();
            return;
        }

        String[] parts = path.split("/");
        if (parts.length >= 4) {
            String podName = parts[parts.length - 1];
            String namespace = parts[parts.length - 2];

            OutputStream out = new OutputStream() {
                @Override
                public void write(int b) throws IOException {
                    write(new byte[]{(byte) b}, 0, 1);
                }

                @Override
                public void write(byte[] b, int off, int len) throws IOException {
                    if (session.isOpen()) {
                        session.sendMessage(new TextMessage(new String(b, off, len)));
                    }
                }
            };

            LogWatch watch = k8sExecService.watchLogs(namespace, podName, 100, out);

            logWatches.put(session.getId(), watch);
        } else {
            session.close();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        LogWatch watch = logWatches.remove(session.getId());
        if (watch != null) {
            watch.close();
        }
    }
}
