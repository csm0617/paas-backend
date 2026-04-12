package com.csm.paas.domain.application;

public record ProbeSpec(String path, int port, int initialDelaySeconds, int periodSeconds) {
    public ProbeSpec {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Probe path cannot be null or empty");
        }
        if (port <= 0 || port > 65535) {
            throw new IllegalArgumentException("Invalid probe port");
        }
        if (initialDelaySeconds < 0 || periodSeconds <= 0) {
            throw new IllegalArgumentException("Invalid delay or period");
        }
    }
}
