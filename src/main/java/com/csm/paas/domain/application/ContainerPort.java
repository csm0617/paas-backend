package com.csm.paas.domain.application;

public record ContainerPort(int port, String protocol, Boolean enableNodePort, Integer nodePort) {
    public ContainerPort {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Invalid port number");
        }
        if (protocol == null || protocol.isBlank()) {
            protocol = "TCP";
        } else {
            protocol = protocol.toUpperCase();
            if (!protocol.equals("TCP") && !protocol.equals("UDP") && !protocol.equals("SCTP")) {
                throw new IllegalArgumentException("Protocol must be TCP, UDP, or SCTP");
            }
        }
        if (enableNodePort == null) {
            enableNodePort = false;
        }
        if (nodePort != null && (nodePort < 30000 || nodePort > 32767)) {
            throw new IllegalArgumentException("NodePort must be between 30000 and 32767");
        }
    }
    
    public ContainerPort(int port, String protocol, Integer nodePort) {
        this(port, protocol, false, nodePort);
    }
    
    public ContainerPort(int port, String protocol) {
        this(port, protocol, false, null);
    }
}
