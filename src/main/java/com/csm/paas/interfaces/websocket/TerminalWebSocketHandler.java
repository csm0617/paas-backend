package com.csm.paas.interfaces.websocket;

import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.dsl.ExecWatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TerminalWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(TerminalWebSocketHandler.class);

    private final KubernetesClient kubernetesClient;
    private final Map<String, ExecWatch> execWatches = new ConcurrentHashMap<>();

    public TerminalWebSocketHandler(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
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

            ExecWatch watch = kubernetesClient.pods()
                    .inNamespace(namespace)
                    .withName(podName)
                    .redirectingInput()
                    .redirectingOutput()
                    .redirectingError()
                    .withTTY()
                    .exec("sh");

            execWatches.put(session.getId(), watch);

            Thread pump = new Thread(() -> {
                try {
                    byte[] buffer = new byte[1024];
                    int len;
                    while ((len = watch.getOutput().read(buffer)) != -1) {
                        if (session.isOpen()) {
                            session.sendMessage(new TextMessage(new String(buffer, 0, len)));
                        }
                    }
                } catch (IOException e) {
                    log.warn("Terminal output stream error", e);
                } catch (Exception e) {
                    log.warn("Terminal output pump error", e);
                }
            }, "terminal-output-pump-" + session.getId());
            pump.setDaemon(true);
            pump.start();
        } else {
            session.close();
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        ExecWatch watch = execWatches.get(session.getId());
        if (watch != null) {
            watch.getInput().write(message.getPayload().getBytes());
            watch.getInput().flush();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        ExecWatch watch = execWatches.remove(session.getId());
        if (watch != null) {
            watch.close();
        }
    }
}
