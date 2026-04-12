package com.csm.paas.interfaces.websocket;

import io.fabric8.kubernetes.client.KubernetesClient;
import io.fabric8.kubernetes.client.dsl.ExecListener;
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

            try {
                ExecWatch watch = kubernetesClient.pods()
                        .inNamespace(namespace)
                        .withName(podName)
                        .redirectingInput()
                        .redirectingOutput()
                        .redirectingError()
                        .withTTY()
                        .usingListener(new SimpleListener(session))
                        .exec("sh", "-c", "bash || sh");

                execWatches.put(session.getId(), watch);

                // Read output stream in a separate thread
                new Thread(() -> {
                    try {
                        byte[] buffer = new byte[1024];
                        int read;
                        while ((read = watch.getOutput().read(buffer)) != -1) {
                            if (session.isOpen()) {
                                session.sendMessage(new TextMessage(new String(buffer, 0, read)));
                            } else {
                                break;
                            }
                        }
                    } catch (IOException e) {
                        if (e.getMessage() != null && (e.getMessage().contains("closed") || e.getMessage().contains("Stream closed"))) {
                            log.warn("Terminal output stream closed for pod: {}", podName);
                            try {
                                if (session.isOpen()) {
                                    session.sendMessage(new TextMessage("\r\n[Terminal connection closed or shell not found in container]\r\n"));
                                    session.close();
                                }
                            } catch (IOException ex) {
                                log.error("Error closing session after stream closed", ex);
                            }
                        } else {
                            log.error("Error reading output stream", e);
                        }
                    }
                }).start();
            } catch (Exception e) {
                log.error("Failed to establish terminal connection to pod {} in namespace {}", podName, namespace, e);
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage("\r\n[Failed to connect to pod terminal: " + e.getMessage() + "]\r\n"));
                    session.close();
                }
            }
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

    private static class SimpleListener implements ExecListener {
        private final WebSocketSession session;

        public SimpleListener(WebSocketSession session) {
            this.session = session;
        }

        @Override
        public void onOpen() {
            log.info("Exec watch opened for session: {}", session.getId());
        }

        @Override
        public void onFailure(Throwable t, Response failureResponse) {
            log.error("Exec watch failed for session: {}", session.getId(), t);
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage("\r\n[Terminal error: " + t.getMessage() + "]\r\n"));
                    session.close();
                }
            } catch (IOException e) {
                log.error("Error closing session on failure", e);
            }
        }

        @Override
        public void onClose(int code, String reason) {
            log.info("Exec watch closed for session: {} code: {}, reason: {}", session.getId(), code, reason);
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage("\r\n[Terminal closed]\r\n"));
                    session.close();
                }
            } catch (IOException e) {
                log.error("Error closing session", e);
            }
        }
    }
}
