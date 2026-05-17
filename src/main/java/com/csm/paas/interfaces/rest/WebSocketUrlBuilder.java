package com.csm.paas.interfaces.rest;

import jakarta.servlet.http.HttpServletRequest;

public final class WebSocketUrlBuilder {

    private static final String TERMINAL_PATH_TEMPLATE = "%s://%s%s/api/v1/ws/pods/terminal/%s/%s";

    private WebSocketUrlBuilder() {
    }

    public static String buildTerminalUrl(HttpServletRequest request, String namespace, String podName) {
        String scheme = request.isSecure() ? "wss" : "ws";
        String host = request.getServerName();
        int port = request.getServerPort();
        boolean isDefaultPort = ("ws".equals(scheme) && port == 80) || ("wss".equals(scheme) && port == 443);
        String portPart = isDefaultPort ? "" : ":" + port;
        return String.format(TERMINAL_PATH_TEMPLATE, scheme, host, portPart, namespace, podName);
    }
}
